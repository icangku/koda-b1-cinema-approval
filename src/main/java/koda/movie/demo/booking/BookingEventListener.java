package koda.movie.demo.booking;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingEventListener {

  private final BookingNotificationService bookingNotificationService;

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onBookingHeld(BookingHeld event) {
    bookingNotificationService.sendBookingHeld(event);
  }
}
