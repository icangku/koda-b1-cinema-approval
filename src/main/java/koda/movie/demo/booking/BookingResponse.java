package koda.movie.demo.booking;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record BookingResponse(
    Long id,
    Long userId,
    Long showtimeId,
    BookingStatus status,
    BigDecimal totalAmount,
    OffsetDateTime expiresAt,
    OffsetDateTime createdAt,
    List<BookingItemResponse> items) {

  public static BookingResponse from(Booking booking) {
    return new BookingResponse(
        booking.getId(),
        booking.getUserId(),
        booking.getShowtime().getId(),
        booking.getStatus(),
        booking.getTotalAmount(),
        booking.getExpiresAt(),
        booking.getCreatedAt(),
        booking.getItems().stream().map(BookingItemResponse::from).toList());
  }
}
