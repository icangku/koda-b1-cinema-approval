package koda.movie.demo.movie;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MovieRequest(
    @NotBlank(message = "Movie title is required")
    @Size(max = 180, message = "Movie title must be at most 180 characters")
    String title,

    String synopsis,

    @NotBlank(message = "Genre is required")
    @Size(max = 60, message = "Genre must be at most 60 characters")
    String genre,

    @NotNull(message = "Duration in minutes is required")
    @Positive(message = "Duration must be greater than 0")
    Integer durationMinutes,

    @NotBlank(message = "Rating is required")
    @Size(max = 20, message = "Rating must be at most 20 characters")
    String rating,

    LocalDate releaseDate,

    Boolean isActive) {
}
