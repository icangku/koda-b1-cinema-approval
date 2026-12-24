package koda.movie.demo.showtime;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ShowtimeResponse(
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
    long availableSeats,
    long totalSeats,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt) {

  public static ShowtimeResponse from(Showtime showtime, long availableSeats, long totalSeats) {
    return new ShowtimeResponse(
        showtime.getId(),
        showtime.getMovie().getId(),
        showtime.getMovie().getTitle(),
        showtime.getMovie().getDurationMinutes(),
        showtime.getStudio().getId(),
        showtime.getStudio().getName(),
        showtime.getStudio().getCinema().getId(),
        showtime.getStudio().getCinema().getName(),
        showtime.getStartTime(),
        showtime.getEndTime(),
        showtime.getPrice(),
        showtime.getStatus(),
        availableSeats,
        totalSeats,
        showtime.getCreatedAt(),
        showtime.getUpdatedAt());
  }
}
