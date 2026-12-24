package koda.movie.demo.studio;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudioRepository extends JpaRepository<Studio, Long> {
  boolean existsByCinemaIdAndNameIgnoreCase(Long cinemaId, String name);

  boolean existsByCinemaIdAndNameIgnoreCaseAndIdNot(Long cinemaId, String name, Long id);

  Page<Studio> findByCinemaId(Long cinemaId, Pageable pageable);

  Page<Studio> findByCinemaIdAndStudioTypeIgnoreCase(Long cinemaId, String studioType, Pageable pageable);

  Page<Studio> findByStudioTypeIgnoreCase(String studioType, Pageable pageable);

  List<Studio> findByCinemaIdOrderByNameAsc(Long cinemaId);
}
