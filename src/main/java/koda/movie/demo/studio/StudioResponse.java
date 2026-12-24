package koda.movie.demo.studio;

import java.time.OffsetDateTime;

public record StudioResponse(
    Long id,
    Long cinemaId,
    String cinemaName,
    String name,
    String studioType,
    Integer capacity,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt) {
  public static StudioResponse from(Studio studio) {
    return new StudioResponse(
        studio.getId(),
        studio.getCinema().getId(),
        studio.getCinema().getName(),
        studio.getName(),
        studio.getStudioType(),
        studio.getCapacity(),
        studio.getCreatedAt(),
        studio.getUpdatedAt());
  }
}