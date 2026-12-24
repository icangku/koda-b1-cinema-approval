package koda.movie.demo.booking;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.LockModeType;

public interface BookingRepository extends JpaRepository<Booking, Long> {

  @EntityGraph(attributePaths = { "items", "items.showtimeSeat", "items.showtimeSeat.seat" })
  Optional<Booking> findWithItemsById(Long id);

  @EntityGraph(attributePaths = { "items", "items.showtimeSeat", "items.showtimeSeat.seat" })
  List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

  @Transactional(propagation = Propagation.SUPPORTS, readOnly = true)
  @Query("""
      SELECT b.id FROM Booking b
      WHERE b.status = :status AND b.expiresAt <= :now
      ORDER BY b.expiresAt ASC, b.id ASC
      """)
  List<Long> findDueIds(
      @Param("status") BookingStatus status,
      @Param("now") OffsetDateTime now,
      Pageable pageable);

  Optional<Booking> findByIdAndUserId(Long id, Long userId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT b FROM Booking b WHERE b.id = :id")
  Optional<Booking> lockById(@Param("id") Long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("""
      SELECT DISTINCT b FROM Booking b
      LEFT JOIN FETCH b.items i
      LEFT JOIN FETCH i.showtimeSeat
      WHERE b.id = :id
      """)
  Optional<Booking> lockByIdWithItems(@Param("id") Long id);
}
