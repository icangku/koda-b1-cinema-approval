package koda.movie.demo.booking;

import java.time.OffsetDateTime;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import koda.movie.demo.booking.BookingNotificationClient.NotificationPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingNotificationWorker {

  private final BookingNotificationRepository notificationRepository;
  private final BookingNotificationClient notificationClient;
  private final TransactionTemplate transactionTemplate;

  @Async
  public void processAsync(Long notificationId) {
    BookingNotification claimed = transactionTemplate.execute(status -> {
      int updated = notificationRepository.claimForSending(notificationId, OffsetDateTime.now());
      if (updated == 0) {
        return null;
      }
      return notificationRepository.findById(notificationId).orElse(null);
    });

    if (claimed == null) {
      return;
    }

    try {
      notificationClient.sendBookingHeld(
          new NotificationPayload(claimed.getBookingId(), claimed.getEventType()));
      updateStatus(notificationId, BookingNotificationStatus.QUEUED, null);
    } catch (ResourceAccessException ex) {
      log.warn("Timeout or I/O error sending notification id={}, marking UNKNOWN: {}",
          notificationId, ex.getMessage());
      updateStatus(notificationId, BookingNotificationStatus.UNKNOWN, ex.getMessage());
    } catch (RestClientResponseException ex) {
      log.error("Notification service rejected notification id={}, status={}",
          notificationId, ex.getStatusCode());
      updateStatus(notificationId, BookingNotificationStatus.FAILED, ex.getMessage());
    } catch (RuntimeException ex) {
      log.error("Unexpected error sending notification id={}", notificationId, ex);
      updateStatus(notificationId, BookingNotificationStatus.FAILED, ex.getMessage());
    }
  }

  private void updateStatus(Long notificationId, BookingNotificationStatus status, String lastError) {
    transactionTemplate.executeWithoutResult(tx -> notificationRepository.findById(notificationId)
        .ifPresent(notification -> {
          notification.setStatus(status);
          notification.setLastError(lastError);
          notificationRepository.save(notification);
        }));
  }
}
