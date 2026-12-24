package koda.movie.demo.movie;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovieRepository extends JpaRepository<Movie, Long> {

  boolean existsByTitleIgnoreCaseAndReleaseDate(String title, LocalDate releaseDate);

  boolean existsByTitleIgnoreCaseAndReleaseDateAndIdNot(String title, LocalDate releaseDate, Long id);

  @Query("""
      SELECT m FROM Movie m
      WHERE (:genre IS NULL OR LOWER(m.genre) = LOWER(:genre))
        AND (:isActive IS NULL OR m.isActive = :isActive)
        AND (:title IS NULL OR LOWER(m.title) LIKE LOWER(CONCAT('%', :title, '%')))
      """)
  Page<Movie> searchMovies(
      @Param("title") String title,
      @Param("genre") String genre,
      @Param("isActive") Boolean isActive,
      Pageable pageable);
}
