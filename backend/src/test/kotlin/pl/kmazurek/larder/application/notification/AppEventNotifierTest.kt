package pl.kmazurek.larder.application.notification

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.transaction.annotation.EnableTransactionManagement
import pl.kmazurek.larder.application.service.NotificationService
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class AppEventNotifierTest {
    private class RecordingNotificationService(private val failing: Boolean = false) : NotificationService {
        val sent = LinkedBlockingQueue<Notification>()

        override fun notify(
            title: String,
            message: String,
            priority: Int,
            tags: List<String>,
        ): Boolean {
            if (failing) throw IllegalStateException("ntfy is down")
            sent += Notification(title, message, priority, tags)
            return true
        }
    }

    private val event = UserRegistered("Jan Kowalski", "jan@example.com")

    @Test
    fun `a registration becomes a low-priority notification with the name and e-mail`() {
        val service = RecordingNotificationService()

        AppEventNotifier(service).on(event)

        assertEquals(
            Notification("KMA Larder: nowe konto", "Jan Kowalski (jan@example.com)", 2, listOf("bust_in_silhouette")),
            service.sent.single(),
        )
    }

    @Test
    fun `an event that is switched off is not sent`() {
        val service = RecordingNotificationService()

        AppEventNotifier(service, events = "none").on(event)

        assertTrue(service.sent.isEmpty())
    }

    @Test
    fun `a failing notification service does not throw`() {
        AppEventNotifier(RecordingNotificationService(failing = true)).on(event)
    }

    @Test
    fun `the event list is all, none or keys, and an unknown key is refused`() {
        assertEquals(AppEventType.entries.toSet(), AppEventNotifier.parseEvents("all"))
        assertEquals(emptySet<AppEventType>(), AppEventNotifier.parseEvents("none"))
        assertEquals(emptySet<AppEventType>(), AppEventNotifier.parseEvents(""))
        assertEquals(setOf(AppEventType.USER_REGISTERED), AppEventNotifier.parseEvents(" User-Registered "))
        assertThrows<IllegalStateException> { AppEventNotifier.parseEvents("user-registered,nope") }
    }

    @Test
    fun `every event type has a unique key`() {
        assertEquals(AppEventType.entries.size, AppEventType.entries.map { it.key }.toSet().size)
    }

    @Configuration
    @EnableAsync
    @EnableTransactionManagement
    @Import(AppEventNotifier::class)
    class Wiring {
        @Bean
        fun notificationService(): NotificationService = RecordingNotificationService()
    }

    @Test
    fun `an event published in the Spring context reaches the notification service on another thread`() {
        AnnotationConfigApplicationContext(Wiring::class.java).use { context ->
            context.publishEvent(event)

            val service = context.getBean(NotificationService::class.java) as RecordingNotificationService
            assertEquals("KMA Larder: nowe konto", service.sent.poll(5, TimeUnit.SECONDS)?.title)
        }
    }
}
