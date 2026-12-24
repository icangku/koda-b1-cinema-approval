package koda.movie.demo.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class BookingNotificationService {

  private static final String EVENT_BOOKING_HELD = "BOOKING_HELD";

  private final BookingNotificationProperties properties;
  private final BookingNotificationRepository notificationRepository;
  private final BookingNotificationWorker notificationWorker;
  private final TransactionTemplate requiresNewTx;

  public BookingNotificationService(
      BookingNotificationProperties properties,
      BookingNotificationRepository notificationRepository,
      BookingNotificationWorker notificationWorker,
      PlatformTransactionManager transactionManager) {
    this.properties = properties;
    this.notificationRepository = notificationRepository;
    this.notificationWorker = notificationWorker;
    this.requiresNewTx = new TransactionTemplate(transactionManager);
    this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  }

  public void sendBookingHeld(BookingHeld event) {
    log.info(
        "Dispatching BOOKING_HELD notification: bookingId={}, userId={}, showtimeId={}, seatIds={}, totalAmount={}, expiresAt={}",
        event.bookingId(),
        event.userId(),
        event.showtimeId(),
        event.showtimeSeatIds(),
        event.totalAmount(),
        event.expiresAt());

    if (!properties.enabled()) {
      return;
    }

    Long notificationId = requiresNewTx.execute(status -> notificationRepository
        .findByBookingIdAndEventType(event.bookingId(), EVENT_BOOKING_HELD)
        .orElseGet(() -> notificationRepository.save(
            new BookingNotification(event.bookingId(), EVENT_BOOKING_HELD)))
        .getId());

    if (notificationId != null) {
      notificationWorker.processAsync(notificationId);
    }
  }
}
