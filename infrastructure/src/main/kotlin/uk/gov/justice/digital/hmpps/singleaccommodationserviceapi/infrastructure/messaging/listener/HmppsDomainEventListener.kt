package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.listener

import com.fasterxml.jackson.annotation.JsonProperty
import io.awspring.cloud.sqs.annotation.SqsListener
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import tools.jackson.databind.json.JsonMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.InboxEventEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ProcessedStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.service.InboxEventService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.sentry.SentryService
import java.time.Instant
import java.util.UUID

@ConditionalOnProperty(
  name = ["hmpps.sqs.enabled"],
  havingValue = "true",
)
@Component
class HmppsDomainEventListener(
  private val jsonMapper: JsonMapper,
  private val inboxEventService: InboxEventService,
  private val sentryService: SentryService,
) {
  private val log = LoggerFactory.getLogger(this::class.java)

  @SqsListener("sas-domain-events-queue", factory = "hmppsQueueContainerFactoryProxy")
  // Logs and reports any failure to Sentry before rethrowing so the message is retried/dead-lettered
  @Suppress("TooGenericExceptionCaught")
  fun processMessage(msg: String) {
    try {
      val (message) = jsonMapper.readValue(msg, SQSMessage::class.java)
      val event = jsonMapper.readValue(message, HmppsDomainEvent::class.java)
      inboxEventService.saveInboxEvent(
        InboxEventEntity(
          id = UUID.randomUUID(),
          eventType = event.eventType,
          eventDetailUrl = event.detailUrl,
          eventOccurredAt = event.occurredAt,
          createdAt = Instant.now(),
          processedStatus = ProcessedStatus.PENDING,
          processedAt = null,
          payload = message,
        ),
      )
    } catch (e: Exception) {
      log.error("Exception caught in HmppsDomainEventListener", e)
      sentryService.captureException(e)
      throw e
    }
  }

  data class SQSMessage(
    @JsonProperty("Message") val message: String,
  )
}
