package koda.movie.demo.cinema;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CinemaRepository extends JpaRepository<Cinema, Long> {
  boolean existsByNameIgnoreCaseAndCityIgnoreCase(String name, String city);

  boolean existsByNameIgnoreCaseAndCityIgnoreCaseAndIdNot(String name, String city, Long id);

  Page<Cinema> findByCityIgnoreCase(String city, Pageable pageable);

  Page<Cinema> findByNameContainingIgnoreCaseOrCityContainingIgnoreCase(String name, String city, Pageable pageable);
}
