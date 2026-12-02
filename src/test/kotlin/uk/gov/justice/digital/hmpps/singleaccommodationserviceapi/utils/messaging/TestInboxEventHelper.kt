package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.messaging

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component
import software.amazon.awssdk.services.sns.model.MessageAttributeValue
import software.amazon.awssdk.services.sns.model.PublishRequest
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.IncomingHmppsDomainEventType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.PersonIdentifier
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.PersonReference
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.SnsDomainEvent
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ProcessedStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.InboxEventRepository
import uk.gov.justice.hmpps.sqs.HmppsQueueService
import uk.gov.justice.hmpps.sqs.MissingQueueException
import uk.gov.justice.hmpps.sqs.MissingTopicException
import uk.gov.justice.hmpps.sqs.countAllMessagesOnQueue
import java.time.Duration.ZERO
import java.time.Duration.ofMillis
import java.time.Duration.ofSeconds
import java.time.OffsetDateTime

@Component
class TestInboxEventHelper(
  private val inboxEventRepository: InboxEventRepository,
  private val jsonMapper: JsonMapper,
  private val hmppsQueueService: HmppsQueueService,
  @Value($$"${hmpps.sqs.queues.sas-domain-events-queue.subscribeFilter}")
  private val subscribeFilter: String,
) {

  private val subscribeFilterMap: Map<String, List<String>> =
    jsonMapper.readValue(subscribeFilter)

  private fun validateEventSubscription(eventType: String) {
    if (!subscribeFilterMap["eventType"]!!.contains(eventType)) {
      throw IllegalArgumentException("Event type not in subscribe filter: $eventType")
    }
  }

  private val domainTopic by lazy {
    hmppsQueueService.findByTopicId("hmpps-domain-event-topic")
      ?: throw MissingTopicException("hmpps-domain-event-topic topic not found")
  }

  private val sasDomainEventsQueue by lazy {
    hmppsQueueService.findByQueueId("sas-domain-events-queue")
      ?: throw MissingQueueException("sas-domain-events-queue queue not found")
  }

  fun awaitNoMessagesInFlight() {
    await
      .atMost(ofSeconds(5))
      .pollDelay(ZERO)
      .pollInterval(ofMillis(20))
      .untilAsserted {
        val messageCount = sasDomainEventsQueue.sqsClient
          .countAllMessagesOnQueue(sasDomainEventsQueue.queueUrl)
          .get()
        assertThat(messageCount).isZero()
      }
  }
  fun assertAllInboxMessagesProcessed(count: Int) {
    assertExpectedInboxEvents(ProcessedStatus.PROCESSED, count)
  }

  fun assertMessageProcessed() = assertAllInboxMessagesProcessed(1)

  fun assertExpectedInboxEvents(processedStatus: ProcessedStatus, count: Int) {
    await
      .atMost(ofSeconds(10))
      .pollDelay(ZERO)
      .pollInterval(ofMillis(20))
      .untilAsserted {
        assertThat(
          inboxEventRepository.findAllByProcessedStatus(processedStatus, Pageable.unpaged()),
        ).hasSize(count)
      }
  }

  fun publish(message: String, eventType: String) {
    validateEventSubscription(eventType)
    domainTopic.snsClient.publish(
      PublishRequest.builder()
        .topicArn(domainTopic.arn)
        .message(message)
        .messageAttributes(
          mapOf(
            "eventType" to MessageAttributeValue.builder().dataType("String").stringValue(eventType).build(),
          ),
        ).build(),
    )
  }

  fun publish(domainEvent: SnsDomainEvent) {
    validateEventSubscription(domainEvent.eventType)
    val message = jsonMapper.writeValueAsString(domainEvent)
    publish(message, domainEvent.eventType)
  }

  data class TestPersonIdentifier(
    val name: String,
    val value: String,
  ) {
    companion object {
      fun forCrn(crn: String) = TestPersonIdentifier("CRN", crn)
    }
  }

  fun publish(
    messageType: IncomingHmppsDomainEventType,
    personIdentifier: TestPersonIdentifier?,
    detailUrl: String?,
    additionalInformation: Map<String, Any?>? = null,
  ) {
    val personReference =
      personIdentifier?.let {
        PersonReference(
          listOf(PersonIdentifier(personIdentifier.name, personIdentifier.value)),
        )
      } ?: PersonReference()
    val snsDomainEvent = SnsDomainEvent(
      eventType = messageType.typeName,
      version = 1,
      description = "Test ${messageType.typeName} event for ${personIdentifier?.value}",
      detailUrl = detailUrl,
      occurredAt = OffsetDateTime.now(),
      personReference = personReference,
      additionalInformation = additionalInformation,
    )
    publish(snsDomainEvent)
  }

  fun assertInboxEvent(
    personIdentifier: TestPersonIdentifier,
    eventType: String,
    eventDetailUrl: String?,
    processedStatus: ProcessedStatus,
  ) {
    await
      .atMost(ofSeconds(10))
      .pollDelay(ZERO)
      .pollInterval(ofMillis(20))
      .untilAsserted {
        val inboxEvents = inboxEventRepository.findAll()
        assertThat(inboxEvents).hasSize(1)
        val inboxEvent = inboxEvents.first()
        val event = jsonMapper.readValue(inboxEvent.payload, SnsDomainEvent::class.java)
        assertThat(event.personReference[personIdentifier.name]).isEqualTo(personIdentifier.value)
        assertThat(inboxEvent.eventType).isEqualTo(eventType)
        assertThat(inboxEvent.eventDetailUrl).isEqualTo(eventDetailUrl)
        assertThat(inboxEvent.processedStatus).isEqualTo(processedStatus)
      }
  }
}
