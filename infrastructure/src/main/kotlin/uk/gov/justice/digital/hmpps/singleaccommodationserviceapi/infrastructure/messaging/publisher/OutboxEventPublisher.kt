package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.publisher

import com.fasterxml.jackson.databind.ObjectMapper
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import software.amazon.awssdk.services.sns.model.MessageAttributeValue
import software.amazon.awssdk.services.sns.model.PublishRequest
import software.amazon.awssdk.services.sns.model.PublishResponse
import tools.jackson.databind.json.JsonMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.config.HmppsDomainEventUrlConfig
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.AccommodationDeletedDomainEvent
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.AccommodationPersonArrivedDomainEvent
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.AccommodationUpdatedDomainEvent
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.SingleAccommodationServiceDomainEventType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.OutboxEventEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ProcessedStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.OutboxEventRepository
import uk.gov.justice.hmpps.sqs.HmppsQueueService
import uk.gov.justice.hmpps.sqs.MissingTopicException
import java.time.ZoneOffset

@ConditionalOnProperty(
  name = ["hmpps.sqs.enabled"],
  havingValue = "true",
)
@Component
class OutboxEventPublisher(
  private val jsonMapper: JsonMapper,
  private val outboxEventRepository: OutboxEventRepository,
  private val hmppsQueueService: HmppsQueueService,
  private val domainEventBuilder: HmppsDomainEventBuilder,
) {
  private val log = LoggerFactory.getLogger(this::class.java)

  private val domainTopic by lazy {
    hmppsQueueService.findByTopicId("hmpps-domain-event-topic")
      ?: throw MissingTopicException("hmpps-domain-event-topic topic not found")
  }

  @Scheduled(fixedRateString = $$"${scheduling.fixed-delay}")
  @SchedulerLock(
    name = "OutboxEventPublisher",
    lockAtMostFor = $$"${shedlock.outbox-event-publisher.lock-at-most-for}",
    lockAtLeastFor = $$"${shedlock.outbox-event-publisher.lock-at-least-for}",
  )
  @Transactional
  fun publish() {
    val outboxEventsToPublish = outboxEventRepository.findAllByProcessedStatus(ProcessedStatus.PENDING)
    if (outboxEventsToPublish.isEmpty()) {
      return
    }
    outboxEventsToPublish.forEach {
      log.debug("Publishing Event [{}]", it.id)
      val eventType = SingleAccommodationServiceDomainEventType.from(it.domainEventType)!!
      val publishResult = publishHmppsDomainEvent(outboxEventEntity = it, eventType)
      log.info(
        "Emitted SNS event (Message Id: ${publishResult.messageId()}, " +
          "Sequence Id: ${publishResult.sequenceNumber()}) " +
          "for Outbox Event: ${it.id} of type: $eventType",
      )
      it.processedStatus = ProcessedStatus.PROCESSED
      outboxEventRepository.save(it)
    }
  }

  private fun publishHmppsDomainEvent(
    outboxEventEntity: OutboxEventEntity,
    eventType: SingleAccommodationServiceDomainEventType,
  ): PublishResponse {
    val snsEvent = domainEventBuilder.build(outboxEventEntity, eventType)

    return domainTopic.snsClient.publish(
      PublishRequest.builder()
        .topicArn(domainTopic.arn)
        .message(jsonMapper.writeValueAsString(snsEvent))
        .messageAttributes(
          mapOf(
            "eventType" to MessageAttributeValue.builder().dataType("String").stringValue(snsEvent.eventType).build(),
          ),
        ).build(),
    ).get()
  }
}

@Service
class HmppsDomainEventBuilder(
  private val hmppsDomainEventUrlConfig: HmppsDomainEventUrlConfig,
  private val objectMapper: ObjectMapper,
) {

  fun build(
    outboxEventEntity: OutboxEventEntity,
    eventType: SingleAccommodationServiceDomainEventType,
  ): HmppsDomainEvent {
    val detailUrl = hmppsDomainEventUrlConfig.getUrlForDomainEventId(eventType, outboxEventEntity.aggregateId)
    val corePersonAddressId = getCprAddressIdFromOutboxEventPayload(outboxEventEntity, eventType)
    return HmppsDomainEvent(
      eventType = eventType.typeName,
      detailUrl = detailUrl,
      version = 1,
      description = eventType.typeDescription,
      occurredAt = outboxEventEntity.createdAt.atOffset(ZoneOffset.UTC),
      additionalInformation = buildMap {
        put("messageId", outboxEventEntity.id.toString())
        corePersonAddressId?.let {
          put("corePersonAddressId", it.toString())
        }
      },
    )
  }

  private fun getCprAddressIdFromOutboxEventPayload(
    outboxEventEntity: OutboxEventEntity,
    eventType: SingleAccommodationServiceDomainEventType,
  ) = when (eventType) {
    SingleAccommodationServiceDomainEventType.SAS_ACCOMMODATION_UPDATED -> {
      val event = objectMapper.readValue(outboxEventEntity.payload, AccommodationUpdatedDomainEvent::class.java)
      event.cprAddressId
    }
    SingleAccommodationServiceDomainEventType.SAS_ACCOMMODATION_DELETED -> {
      val event = objectMapper.readValue(outboxEventEntity.payload, AccommodationDeletedDomainEvent::class.java)
      event.cprAddressId
    }
    SingleAccommodationServiceDomainEventType.SAS_ACCOMMODATION_PERSON_ARRIVED -> {
      val event = objectMapper.readValue(outboxEventEntity.payload, AccommodationPersonArrivedDomainEvent::class.java)
      event.cprAddressId
    }
    else -> null
  }
}
