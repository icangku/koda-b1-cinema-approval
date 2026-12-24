package koda.movie.demo.studio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import koda.movie.demo.cinema.Cinema;
import koda.movie.demo.cinema.CinemaService;
import koda.movie.demo.exception.DuplicateResourceException;
import koda.movie.demo.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudioService {

  private final StudioRepository studioRepository;
  private final CinemaService cinemaService;

  @Transactional
  public StudioResponse create(StudioRequest request) {
    Cinema cinema = cinemaService.getCinemaEntity(request.cinemaId());
    String name = request.name().trim();

    if (studioRepository.existsByCinemaIdAndNameIgnoreCase(cinema.getId(), name)) {
      throw new DuplicateResourceException(
          "Studio '" + name + "' already exists in cinema id " + cinema.getId());
    }

    Studio studio = Studio.builder()
        .name(name)
        .studioType(request.studioType().trim().toUpperCase())
        .capacity(request.capacity())
        .build();

    cinema.addStudio(studio);
    Studio saved = studioRepository.save(studio);
    return StudioResponse.from(saved);
  }

  public Page<StudioResponse> findAll(Long cinemaId, String studioType, Pageable pageable) {
    boolean hasCinema = cinemaId != null;
    boolean hasType = StringUtils.hasText(studioType);

    Page<Studio> page;
    if (hasCinema && hasType) {
      page = studioRepository.findByCinemaIdAndStudioTypeIgnoreCase(
          cinemaId, studioType.trim(), pageable);
    } else if (hasCinema) {
      page = studioRepository.findByCinemaId(cinemaId, pageable);
    } else if (hasType) {
      page = studioRepository.findByStudioTypeIgnoreCase(studioType.trim(), pageable);
    } else {
      page = studioRepository.findAll(pageable);
    }

    return page.map(StudioResponse::from);
  }

  public StudioResponse findById(Long id) {
    return StudioResponse.from(getStudioEntity(id));
  }

  @Transactional
  public StudioResponse update(Long id, StudioRequest request) {
    Studio studio = getStudioEntity(id);
    Cinema targetCinema = cinemaService.getCinemaEntity(request.cinemaId());
    String name = request.name().trim();

    if (studioRepository.existsByCinemaIdAndNameIgnoreCaseAndIdNot(targetCinema.getId(), name, id)) {
      throw new DuplicateResourceException(
          "Studio '" + name + "' already exists in cinema id " + targetCinema.getId());
    }

    studio.setCinema(targetCinema);
    studio.setName(name);
    studio.setStudioType(request.studioType().trim().toUpperCase());
    studio.setCapacity(request.capacity());

    return StudioResponse.from(studioRepository.save(studio));
  }

  @Transactional
  public void delete(Long id) {
    Studio studio = getStudioEntity(id);
    studioRepository.delete(studio);
  }

  public Studio getStudioEntity(Long id) {
    return studioRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Studio not found with id: " + id));
  }
}