package koda.movie.demo.seat;

import java.time.OffsetDateTime;

public record SeatResponse(
    Long id,
    Long studioId,
    String studioName,
    String seatNumber,
    String rowLabel,
    String seatType,
    Boolean isAvailable,
    OffsetDateTime createdAt) {
  public static SeatResponse from(Seat seat) {
    return new SeatResponse(seat.getId(), seat.getStudio().getId(), seat.getStudio().getName(), seat.getSeatNumber(),
        seat.getRowLabel(), seat.getSeatType(), seat.getIsAvailable(), seat.getCreatedAt());
  }
}
