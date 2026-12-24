package koda.movie.demo.showtime;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface ShowtimeSeatRepository extends JpaRepository<ShowtimeSeat, Long> {

  long countByShowtimeId(Long showtimeId);

  long countByShowtimeIdAndStatus(Long showtimeId, ShowtimeSeatStatus status);

  @EntityGraph(attributePaths = { "seat", "showtime" })
  Optional<ShowtimeSeat> findByIdAndShowtimeId(Long id, Long showtimeId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("""
      SELECT ss FROM ShowtimeSeat ss
      JOIN FETCH ss.seat
      WHERE ss.showtime.id = :showtimeId
        AND ss.id IN :seatIds
      ORDER BY ss.id ASC
      """)
  List<ShowtimeSeat> lockSeatsForBooking(
      @Param("showtimeId") Long showtimeId,
      @Param("seatIds") List<Long> seatIds);

  // DTO Projection dengan JOIN ke Seat (single query, tanpa N+1)
  @Query("""
      SELECT new koda.movie.demo.showtime.ShowtimeSeatResponse(
          ss.id,
          ss.showtime.id,
          seat.id,
          seat.seatNumber,
          seat.rowLabel,
          seat.seatType,
          ss.status,
          ss.price
      )
      FROM ShowtimeSeat ss
      JOIN ss.seat seat
      WHERE ss.showtime.id = :showtimeId
        AND (:status IS NULL OR ss.status = :status)
      ORDER BY seat.rowLabel ASC, seat.seatNumber ASC
      """)
  List<ShowtimeSeatResponse> findSeatAvailability(
      @Param("showtimeId") Long showtimeId,
      @Param("status") ShowtimeSeatStatus status);
}
