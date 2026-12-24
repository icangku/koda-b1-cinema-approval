package koda.movie.demo.booking;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import koda.movie.demo.auth.security.CurrentAccount;
import koda.movie.demo.exception.BadRequestException;
import koda.movie.demo.exception.ResourceNotFoundException;
import koda.movie.demo.exception.ScheduleConflictException;
import koda.movie.demo.showtime.Showtime;
import koda.movie.demo.showtime.ShowtimeRepository;
import koda.movie.demo.showtime.ShowtimeSeat;
import koda.movie.demo.showtime.ShowtimeSeatRepository;
import koda.movie.demo.showtime.ShowtimeSeatStatus;
import koda.movie.demo.showtime.ShowtimeStatus;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingService {

  private static final Duration HOLD_DURATION = Duration.ofMinutes(10);

  private final CurrentAccount currentAccount;
  private final BookingRepository bookingRepository;
  private final ShowtimeRepository showtimeRepository;
  private final ShowtimeSeatRepository showtimeSeatRepository;
  private final ApplicationEventPublisher eventPublisher;

  @PreAuthorize("hasRole('CUSTOMER')")
  @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.READ_COMMITTED)
  public BookingResponse createBooking(CreateBookingRequest request) {
    long userId = currentAccount.requireAnyRole("CUSTOMER");

    List<Long> seatIds = request.showtimeSeatIds().stream()
        .distinct()
        .sorted()
        .toList();

    Showtime showtime = showtimeRepository.findById(request.showtimeId())
        .orElseThrow(() -> new ResourceNotFoundException("Showtime not found with id: " + request.showtimeId()));

    if (showtime.getStatus() != ShowtimeStatus.SCHEDULED) {
      throw new BadRequestException("Showtime is not open for booking");
    }

    List<ShowtimeSeat> lockedSeats = showtimeSeatRepository.lockSeatsForBooking(showtime.getId(), seatIds);
    if (lockedSeats.size() != seatIds.size()) {
      throw new ResourceNotFoundException("One or more requested seats were not found for this showtime");
    }

    BigDecimal totalAmount = BigDecimal.ZERO;
    for (ShowtimeSeat seat : lockedSeats) {
      if (seat.getStatus() != ShowtimeSeatStatus.AVAILABLE) {
        throw new ScheduleConflictException(
            "Seat " + seat.getSeat().getSeatNumber() + " is no longer available");
      }
      seat.setStatus(ShowtimeSeatStatus.HELD);
      totalAmount = totalAmount.add(seat.getPrice());
    }

    OffsetDateTime expiresAt = OffsetDateTime.now().plus(HOLD_DURATION);
    Booking booking = new Booking(userId, showtime, totalAmount, expiresAt);
    for (ShowtimeSeat seat : lockedSeats) {
      booking.addItem(new BookingItem(seat, seat.getPrice()));
    }

    Booking saved = bookingRepository.save(booking);
    eventPublisher.publishEvent(new BookingHeld(
        saved.getId(),
        saved.getUserId(),
        showtime.getId(),
        seatIds,
        saved.getTotalAmount(),
        saved.getExpiresAt()));
    return BookingResponse.from(saved);
  }

  @PreAuthorize("hasRole('CUSTOMER')")
  @Transactional(readOnly = true)
  public List<BookingResponse> findMyBookings() {
    long userId = currentAccount.requireAnyRole("CUSTOMER");
    return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
        .map(BookingResponse::from)
        .toList();
  }

  @PreAuthorize("hasAnyRole('CUSTOMER', 'CINEMA_ADMIN', 'SUPER_ADMIN')")
  @Transactional(readOnly = true)
  public BookingResponse findById(Long id) {
    var activeUser = currentAccount.requireActiveUser();
    Booking booking = bookingRepository.findWithItemsById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));

    boolean isAdmin = activeUser.roles().contains("CINEMA_ADMIN")
        || activeUser.roles().contains("SUPER_ADMIN");
    if (!isAdmin && !booking.getUserId().equals(activeUser.id())) {
      throw new AccessDeniedException("You do not have permission to access this booking");
    }
    return BookingResponse.from(booking);
  }

  @PreAuthorize("hasRole('CUSTOMER')")
  @Transactional
  public BookingResponse cancelBooking(Long id) {
    long userId = currentAccount.requireAnyRole("CUSTOMER");
    Booking booking = bookingRepository.lockByIdWithItems(id)
        .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));

    if (!booking.getUserId().equals(userId)) {
      throw new AccessDeniedException("You do not have permission to cancel this booking");
    }
    if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
      throw new BadRequestException("Only PENDING_PAYMENT bookings can be cancelled");
    }

    booking.setStatus(BookingStatus.CANCELLED);
    for (BookingItem item : booking.getItems()) {
      ShowtimeSeat seat = item.getShowtimeSeat();
      if (seat.getStatus() == ShowtimeSeatStatus.HELD) {
        seat.setStatus(ShowtimeSeatStatus.AVAILABLE);
      }
    }
    return BookingResponse.from(booking);
  }
}
