package koda.movie.demo.booking;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import koda.movie.demo.booking.BookingNotificationClient.NotificationStatusResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingNotificationStatusJob {

  private final BookingNotificationProperties properties;
  private final BookingNotificationRepository notificationRepository;
  private final BookingNotificationClient notificationClient;
  private final TransactionTemplate transactionTemplate;

  @Scheduled(fixedDelayString = "${cinema.notification.reconcile-delay-ms:1000}")
  public void reconcileUnknownNotifications() {
    if (!properties.enabled()) {
      return;
    }

    var unknownNotifications = notificationRepository.findByStatus(BookingNotificationStatus.UNKNOWN);
    for (BookingNotification notification : unknownNotifications) {
      try {
        NotificationStatusResponse response = notificationClient.getStatus(notification.getBookingId());
        if (response != null && "QUEUED".equalsIgnoreCase(response.status())) {
          transactionTemplate.executeWithoutResult(tx -> notificationRepository.findById(notification.getId())
              .ifPresent(entity -> {
                entity.setStatus(BookingNotificationStatus.QUEUED);
                entity.setLastError(null);
                notificationRepository.save(entity);
              }));
          log.info("Reconciled UNKNOWN notification id={} for bookingId={} to QUEUED",
              notification.getId(), notification.getBookingId());
        }
      } catch (RuntimeException ex) {
        log.warn("Failed to reconcile UNKNOWN notification id={} for bookingId={}: {}",
            notification.getId(), notification.getBookingId(), ex.getMessage());
      }
    }
  }
}
