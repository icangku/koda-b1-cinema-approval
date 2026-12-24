package koda.movie.demo.cinema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CinemaRequest(
    @NotBlank(message = "Cinema name is required") @Size(max = 120, message = "Cinema name must be at most 120 characters") String name,
    @NotBlank(message = "City is required") @Size(max = 80, message = "City must be at most 80 characters") String city,
    @NotBlank(message = "Address is required") @Size(max = 225, message = "Address must be at most 255 characters") String address) {

}
