package koda.movie.demo.studio;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StudioRequest(
    @NotNull(message = "Cinema ID is required") Long cinemaId,

    @NotBlank(message = "Studio name is required") @Size(max = 80, message = "Studio name must be at most 80 characters") String name,

    @NotBlank(message = "Studio type is required") @Size(max = 40, message = "Studio type must be at most 40 characters") String studioType,

    @NotNull(message = "Capacity is required") @Min(value = 1, message = "Capacity must be at least 1") Integer capacity) {
}