package koda.movie.demo.seat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SeatRequest(
    @NotBlank(message = "Seat number is required") @Size(max = 10, message = "Seat number must be at most 10 characters") String seatNumber,

    @NotBlank(message = "Row label is required") @Size(max = 5, message = "Row label must be at most 5 characters") String rowLabel,

    @Size(max = 30, message = "Seat type must be at most 30 characters") String seatType,

    Boolean isAvailable) {

}
