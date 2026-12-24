package koda.movie.demo.reservation;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import koda.movie.demo.auth.security.CurrentAccount;
import koda.movie.demo.booking.Booking;
import koda.movie.demo.booking.BookingRepository;
import koda.movie.demo.exception.ExtensionConflictException;
import koda.movie.demo.exception.ExtensionNotFoundException;
import koda.movie.demo.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReservationExtensionService {

  private final BookingRepository reservationRepository;
  private final ExtensionRepository extensionRepository;
  private final CurrentAccount currentAccount;

  private Booking lockReservation(long reservationId) {
    return reservationRepository.lockById(reservationId)
        .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));
  }

  private void requireActive(Booking reservation, OffsetDateTime now) {
    if (!reservation.isActiveAt(now)) {
      throw new ExtensionConflictException(
          "Reservasi sudah tidak aktif atau kedaluwarsa");
    }
  }

  @PreAuthorize("hasRole('CUSTOMER')")
  @Transactional(isolation = Isolation.READ_COMMITTED)
  public ExtensionResponse submit(long reservationId, ExtensionRequest request) {
    long customerId = currentAccount.requireAnyRole("CUSTOMER");
    Booking reservation = lockReservation(reservationId);
    if (!reservation.getUserId().equals(customerId)) {
      throw new ResourceNotFoundException("Reservation not found with id: " + reservationId);
    }

    OffsetDateTime now = OffsetDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    requireActive(reservation, now);

    if (extensionRepository.findByReservationId(reservationId).isPresent()) {
      throw new ExtensionConflictException(
          "Reservasi ini sudah memiliki pengajuan");
    }

    ReservationExtension extension = new ReservationExtension(
        reservation,
        customerId,
        request.reason().strip(),
        now,
        reservation.getExpiresAt());
    ReservationExtension saved = extensionRepository.saveAndFlush(extension);
    return ExtensionResponse.from(saved, reservation);
  }

  @PreAuthorize("hasRole('CUSTOMER')")
  @Transactional(readOnly = true)
  public ExtensionResponse findMine(long reservationId) {
    long customerId = currentAccount.requireAnyRole("CUSTOMER");
    Booking reservation = reservationRepository.findByIdAndUserId(reservationId, customerId)
        .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));
    ReservationExtension extension = extensionRepository.findByReservationId(reservationId)
        .orElseThrow(ExtensionNotFoundException::new);
    return ExtensionResponse.from(extension, reservation);
  }
}
