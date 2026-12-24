package koda.movie.demo.movie;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record MovieResponse(
    Long id,
    String title,
    String synopsis,
    String genre,
    Integer durationMinutes,
    String rating,
    LocalDate releaseDate,
    Boolean isActive,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt) {

  public static MovieResponse from(Movie movie) {
    return new MovieResponse(
        movie.getId(),
        movie.getTitle(),
        movie.getSynopsis(),
        movie.getGenre(),
        movie.getDurationMinutes(),
        movie.getRating(),
        movie.getReleaseDate(),
        movie.getIsActive(),
        movie.getCreatedAt(),
        movie.getUpdatedAt());
  }
}
