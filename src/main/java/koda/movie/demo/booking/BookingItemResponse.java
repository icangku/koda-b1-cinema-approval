package koda.movie.demo.booking;

import java.math.BigDecimal;

public record BookingItemResponse(
    Long id,
    Long showtimeSeatId,
    String seatNumber,
    String rowLabel,
    BigDecimal price) {

  public static BookingItemResponse from(BookingItem item) {
    var seat = item.getShowtimeSeat().getSeat();
    return new BookingItemResponse(
        item.getId(),
        item.getShowtimeSeat().getId(),
        seat.getSeatNumber(),
        seat.getRowLabel(),
        item.getPrice());
  }
}
