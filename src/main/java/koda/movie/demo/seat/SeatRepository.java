package koda.movie.demo.seat;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, Long> {
  boolean existsByStudioIdAndSeatNumberIgnoreCase(Long studioId, String seatNumber);

  List<Seat> findByStudioIdOrderByRowLabelAscSeatNumberAsc(Long studioId);

  List<Seat> findByStudioIdAndSeatTypeIgnoreCaseOrderByRowLabelAscSeatNumberAsc(
      Long studioId,
      String seatType);

  List<Seat> findByStudioIdAndIsAvailableOrderByRowLabelAscSeatNumberAsc(
      Long studioId,
      Boolean isAvailable);

  List<Seat> findByStudioIdAndSeatTypeIgnoreCaseAndIsAvailableOrderByRowLabelAscSeatNumberAsc(
      Long studioId,
      String seatType,
      Boolean isAvailable);

  long countByStudioId(Long studioId);
}
