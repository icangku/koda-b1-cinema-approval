package koda.movie.demo.booking;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record BookingHeld(
    Long bookingId,
    Long userId,
    Long showtimeId,
    List<Long> showtimeSeatIds,
    BigDecimal totalAmount,
    OffsetDateTime expiresAt) {
}
