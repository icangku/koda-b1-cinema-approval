package koda.movie.demo.showtime;

import java.math.BigDecimal;

public record ShowtimeSeatResponse(
    Long id,
    Long showtimeId,
    Long seatId,
    String seatNumber,
    String rowLabel,
    String seatType,
    ShowtimeSeatStatus status,
    BigDecimal price) {

  public static ShowtimeSeatResponse from(ShowtimeSeat showtimeSeat) {
    return new ShowtimeSeatResponse(
        showtimeSeat.getId(),
        showtimeSeat.getShowtime().getId(),
        showtimeSeat.getSeat().getId(),
        showtimeSeat.getSeat().getSeatNumber(),
        showtimeSeat.getSeat().getRowLabel(),
        showtimeSeat.getSeat().getSeatType(),
        showtimeSeat.getStatus(),
        showtimeSeat.getPrice());
  }
}
