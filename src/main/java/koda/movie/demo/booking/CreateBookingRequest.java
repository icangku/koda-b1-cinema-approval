package koda.movie.demo.booking;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record CreateBookingRequest(
    @NotNull(message = "showtimeId is required") Long showtimeId,
    @NotEmpty(message = "At least one showtimeSeatId is required") List<@NotNull Long> showtimeSeatIds) {
}
