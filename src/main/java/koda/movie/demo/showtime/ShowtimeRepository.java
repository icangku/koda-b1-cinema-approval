package koda.movie.demo.showtime;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

  // Derived query: daftar jadwal aktif di studio tertentu
  List<Showtime> findByStudioIdAndStatusNotOrderByStartTimeAsc(Long studioId, ShowtimeStatus excludedStatus);

  // EntityGraph untuk mencegah N+1 query saat mengambil detail Showtime + Movie + Studio + Cinema
  @EntityGraph(attributePaths = { "movie", "studio", "studio.cinema" })
  @Query("SELECT s FROM Showtime s WHERE s.id = :id")
  Optional<Showtime> findByIdWithDetails(@Param("id") Long id);

  // Validasi overlap jadwal tayang pada Studio yang sama:
  // Bentrok terjadi jika existing.startTime < newEndTime AND existing.endTime > newStartTime
  @Query("""
      SELECT CASE WHEN COUNT(s) > 0 THEN TRUE ELSE FALSE END
      FROM Showtime s
      WHERE s.studio.id = :studioId
        AND s.status <> :excludedStatus
        AND s.startTime < :endTime
        AND s.endTime > :startTime
        AND (:excludeShowtimeId IS NULL OR s.id <> :excludeShowtimeId)
      """)
  boolean existsOverlappingShowtime(
      @Param("studioId") Long studioId,
      @Param("startTime") OffsetDateTime startTime,
      @Param("endTime") OffsetDateTime endTime,
      @Param("excludedStatus") ShowtimeStatus excludedStatus,
      @Param("excludeShowtimeId") Long excludeShowtimeId);

  // JPQL + DTO Projection + Pagination + Sorting (menghindari N+1 query)
  @Query(
      value = """
          SELECT new koda.movie.demo.showtime.ShowtimeSummaryResponse(
              s.id,
              m.id,
              m.title,
              m.durationMinutes,
              st.id,
              st.name,
              c.id,
              c.name,
              s.startTime,
              s.endTime,
              s.price,
              s.status,
              (SELECT COUNT(ss) FROM ShowtimeSeat ss
               WHERE ss.showtime.id = s.id
                 AND ss.status = koda.movie.demo.showtime.ShowtimeSeatStatus.AVAILABLE)
          )
          FROM Showtime s
          JOIN s.movie m
          JOIN s.studio st
          JOIN st.cinema c
          WHERE (:movieId IS NULL OR m.id = :movieId)
            AND (:studioId IS NULL OR st.id = :studioId)
            AND (:cinemaId IS NULL OR c.id = :cinemaId)
            AND (:status IS NULL OR s.status = :status)
            AND (:fromTime IS NULL OR s.startTime >= :fromTime)
            AND (:toTime IS NULL OR s.startTime <= :toTime)
          """,
      countQuery = """
          SELECT COUNT(s)
          FROM Showtime s
          JOIN s.movie m
          JOIN s.studio st
          JOIN st.cinema c
          WHERE (:movieId IS NULL OR m.id = :movieId)
            AND (:studioId IS NULL OR st.id = :studioId)
            AND (:cinemaId IS NULL OR c.id = :cinemaId)
            AND (:status IS NULL OR s.status = :status)
            AND (:fromTime IS NULL OR s.startTime >= :fromTime)
            AND (:toTime IS NULL OR s.startTime <= :toTime)
          """)
  Page<ShowtimeSummaryResponse> findShowtimeSummaries(
      @Param("movieId") Long movieId,
      @Param("studioId") Long studioId,
      @Param("cinemaId") Long cinemaId,
      @Param("status") ShowtimeStatus status,
      @Param("fromTime") OffsetDateTime fromTime,
      @Param("toTime") OffsetDateTime toTime,
      Pageable pageable);
}
