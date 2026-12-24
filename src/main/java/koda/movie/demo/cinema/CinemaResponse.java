package koda.movie.demo.cinema;

import java.time.OffsetDateTime;

public record CinemaResponse(
    Long id,
    String name,
    String city,
    String address,
    OffsetDateTime createAt,
    OffsetDateTime updatedAt) {
  public static CinemaResponse from(Cinema cinema) {
    return new CinemaResponse(
        cinema.getId(), cinema.getName(), cinema.getCity(), cinema.getAddress(), cinema.getCreatedAt(),
        cinema.getUpdatedAt());
  }
}
