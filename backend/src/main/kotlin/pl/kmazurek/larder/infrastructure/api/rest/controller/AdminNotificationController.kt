package pl.kmazurek.larder.infrastructure.api.rest.controller

import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import pl.kmazurek.larder.application.service.NotificationService
import pl.kmazurek.larder.application.usecase.notification.SendExpiryDigests
import pl.kmazurek.larder.infrastructure.logging.AuditLogger

/**
 * Admin: send the expiry digest or a test notification now (to check the ntfy set-up without waiting)
 */
@RestController
@RequestMapping("/api/admin/notifications")
@PreAuthorize("hasRole('ADMIN')")
class AdminNotificationController(
    private val sendExpiryDigests: SendExpiryDigests,
    private val notificationService: NotificationService,
    private val auditLogger: AuditLogger,
) {
    @PostMapping("/digest")
    fun sendDigest(): ResponseEntity<Map<String, Int>> {
        val sent = sendExpiryDigests.execute()
        auditLogger.log("DIGEST_SENT_MANUALLY", details = mapOf("sent" to sent))
        return ResponseEntity.ok(mapOf("sent" to sent))
    }

    @PostMapping("/test")
    fun sendTest(): ResponseEntity<Map<String, Boolean>> {
        val sent =
            notificationService.notify(
                title = "KMA Larder: test powiadomień",
                message = "Jeśli to czytasz, powiadomienia z aplikacji działają.",
                tags = listOf("white_check_mark"),
            )
        auditLogger.log("NOTIFICATION_TEST_SENT", details = mapOf("sent" to sent))
        return ResponseEntity.ok(mapOf("sent" to sent))
    }
}
