package pl.kmazurek.larder.application.notification

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionalEventListener
import pl.kmazurek.larder.application.service.NotificationService

/**
 * Turns published [AppEvent]s into push notifications.
 *
 * It runs after the publishing transaction commits (nothing is sent for a rolled-back change) and on another
 * thread, so a slow or absent ntfy server never delays or fails the request that caused the event.
 * app.notifications.events chooses the events: "all", "none" or a comma-separated list of keys.
 */
@Component
class AppEventNotifier(
    private val notificationService: NotificationService,
    @Value("\${app.notifications.events:all}") events: String = "all",
) {
    private val logger = LoggerFactory.getLogger(AppEventNotifier::class.java)
    private val enabled: Set<AppEventType> = parseEvents(events)

    init {
        logger.info("Notifications: events {}", enabled.joinToString { it.key }.ifEmpty { "none" })
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    fun on(event: AppEvent) {
        if (event.type !in enabled) {
            logger.debug("Notification for {} is switched off", event.type.key)
            return
        }
        try {
            val notification = event.toNotification()
            notificationService.notify(notification.title, notification.message, notification.priority, notification.tags)
        } catch (ex: Exception) {
            logger.warn("Could not notify about {}: {}", event.type.key, ex.message)
        }
    }

    companion object {
        fun parseEvents(value: String): Set<AppEventType> {
            val keys = value.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            if (keys.isEmpty() || keys == listOf("none")) return emptySet()
            if (keys == listOf("all")) return AppEventType.entries.toSet()
            return keys.map { key ->
                AppEventType.fromKey(key) ?: throw IllegalStateException(
                    "Unknown app.notifications.events entry '$key' (expected all, none or any of: " +
                        AppEventType.entries.joinToString { it.key } + ")",
                )
            }.toSet()
        }
    }
}
