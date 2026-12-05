package pl.kmazurek.larder.application.notification

/**
 * Something that happened in the application and is worth a push notification.
 *
 * A new event takes three steps: a type here (its key is what APP_NOTIFICATIONS_EVENTS lists), a class
 * implementing [AppEvent], and its text in [AppEvent.toNotification]. The use case then publishes it with
 * Spring's ApplicationEventPublisher; [AppEventNotifier] does the rest.
 */
enum class AppEventType(val key: String) {
    USER_REGISTERED("user-registered"),
    ;

    companion object {
        fun fromKey(key: String): AppEventType? = entries.firstOrNull { it.key == key }
    }
}

sealed interface AppEvent {
    val type: AppEventType
}

data class UserRegistered(
    val userName: String,
    val userEmail: String,
) : AppEvent {
    override val type = AppEventType.USER_REGISTERED
}

/** What is pushed: title, Markdown body, priority 1 (min) to 5 (max), emoji tags (https://docs.ntfy.sh/emojis/) */
data class Notification(
    val title: String,
    val message: String,
    val priority: Int = 3,
    val tags: List<String> = emptyList(),
)

/** The text of every event; the compiler asks for a branch when an event is added */
fun AppEvent.toNotification(): Notification =
    when (this) {
        is UserRegistered ->
            Notification(
                title = "KMA Larder: nowe konto",
                message = "$userName ($userEmail)",
                priority = 2,
                tags = listOf("bust_in_silhouette"),
            )
    }
