package koda.movie.demo.booking;

import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import koda.movie.demo.showtime.ShowtimeSeat;
import koda.movie.demo.showtime.ShowtimeSeatStatus;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingExpiryService {

  private final BookingRepository bookingRepository;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public boolean expireOne(Long bookingId) {
    var booking = bookingRepository.lockByIdWithItems(bookingId).orElse(null);
    if (booking == null || !booking.expireIfDue(OffsetDateTime.now())) {
      return false;
    }
    for (BookingItem item : booking.getItems()) {
      ShowtimeSeat seat = item.getShowtimeSeat();
      if (seat.getStatus() == ShowtimeSeatStatus.HELD) {
        seat.setStatus(ShowtimeSeatStatus.AVAILABLE);
      }
    }
    return true;
  }
}
