package koda.movie.demo.reservation;

import java.time.OffsetDateTime;

import koda.movie.demo.booking.Booking;
import koda.movie.demo.booking.BookingStatus;

public record ExtensionResponse(
    long id,
    long reservationId,
    long requestedBy,
    String requestReason,
    ExtensionStatus status,
    OffsetDateTime requestedAt,
    Long decidedBy,
    OffsetDateTime decidedAt,
    String rejectionReason,
    OffsetDateTime originalExpiresAt,
    OffsetDateTime approvedExpiresAt,
    BookingStatus reservationStatus,
    OffsetDateTime expiresAt) {
  public static ExtensionResponse from(
      ReservationExtension extension,
      Booking reservation) {
    return new ExtensionResponse(
        extension.getId(),
        reservation.getId(),
        extension.getRequestedBy(),
        extension.getRequestReason(),
        extension.getStatus(),
        extension.getRequestedAt(),
        extension.getDecidedBy(),
        extension.getDecidedAt(),
        extension.getRejectionReason(),
        extension.getOriginalExpiresAt(),
        extension.getApprovedExpiresAt(),
        reservation.getStatus(),
        reservation.getExpiresAt());
  }
}
