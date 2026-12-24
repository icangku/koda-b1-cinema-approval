package koda.movie.demo.cinema;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import koda.movie.demo.exception.DuplicateResourceException;
import koda.movie.demo.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CinemaService {
  private final CinemaRepository cinemaRepository;

  @Transactional
  public CinemaResponse create(CinemaRequest request) {
    String name = request.name().trim();
    String city = request.city().trim();

    if (cinemaRepository.existsByNameIgnoreCaseAndCityIgnoreCase(name, city)) {
      throw new DuplicateResourceException(
          "Cinema '" + name + "' already exists in city '" + city + "'");
    }

    Cinema cinema = Cinema.builder()
        .name(name)
        .city(city)
        .address(request.address().trim())
        .build();

    return CinemaResponse.from(cinemaRepository.save(cinema));
  }

  public Page<CinemaResponse> findAll(String search, String city, Pageable pageable) {
    Page<Cinema> page;
    if (StringUtils.hasText(search)) {
      String keyword = search.trim();
      page = cinemaRepository.findByNameContainingIgnoreCaseOrCityContainingIgnoreCase(keyword, keyword, pageable);
    } else if (StringUtils.hasText(city)) {
      page = cinemaRepository.findByCityIgnoreCase(city.trim(), pageable);
    } else {
      page = cinemaRepository.findAll(pageable);
    }
    return page.map(CinemaResponse::from);
  }

  public CinemaResponse findById(Long id) {
    return CinemaResponse.from(getCinemaEntity(id));
  }

  @Transactional
  public CinemaResponse update(Long id, CinemaRequest request) {
    Cinema cinema = getCinemaEntity(id);
    String name = request.name().trim();
    String city = request.city().trim();

    if (cinemaRepository.existsByNameIgnoreCaseAndCityIgnoreCaseAndIdNot(name, city, id)) {
      throw new DuplicateResourceException(
          "Cinema '" + name + "' already exists in city '" + city + "'");
    }

    cinema.setName(name);
    cinema.setCity(city);
    cinema.setAddress(request.address().trim());

    return CinemaResponse.from(cinemaRepository.save(cinema));
  }

  @Transactional
  public void delete(Long id) {
    Cinema cinema = getCinemaEntity(id);
    cinemaRepository.delete(cinema);
  }

  public Cinema getCinemaEntity(Long id) {
    return cinemaRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Cinema not found with id: " + id));
  }
}
