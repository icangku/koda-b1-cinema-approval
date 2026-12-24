package koda.movie.demo.showtime;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ShowtimeSummaryResponse(
    Long id,
    Long movieId,
    String movieTitle,
    Integer durationMinutes,
    Long studioId,
    String studioName,
    Long cinemaId,
    String cinemaName,
    OffsetDateTime startTime,
    OffsetDateTime endTime,
    BigDecimal price,
    ShowtimeStatus status,
    long availableSeats) {
}
