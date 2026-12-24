package koda.movie.demo.showtime;

import jakarta.validation.constraints.NotNull;

public record ShowtimeSeatStatusRequest(
    @NotNull(message = "Seat status is required")
    ShowtimeSeatStatus status) {
}
