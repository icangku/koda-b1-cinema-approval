package koda.movie.demo.showtime;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record ShowtimeRequest(
    @NotNull(message = "Movie ID is required")
    Long movieId,

    @NotNull(message = "Studio ID is required")
    Long studioId,

    @NotNull(message = "Start time is required")
    OffsetDateTime startTime,

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.00", message = "Price must be at least 0")
    BigDecimal price) {
}
