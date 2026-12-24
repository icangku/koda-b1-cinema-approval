package koda.movie.demo.movie;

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
public class MovieService {

  private final MovieRepository movieRepository;

  @Transactional
  public MovieResponse create(MovieRequest request) {
    String title = request.title().trim();
    if (request.releaseDate() != null
        && movieRepository.existsByTitleIgnoreCaseAndReleaseDate(title, request.releaseDate())) {
      throw new DuplicateResourceException(
          "Movie '" + title + "' with release date " + request.releaseDate() + " already exists");
    }

    Movie movie = Movie.builder()
        .title(title)
        .synopsis(StringUtils.hasText(request.synopsis()) ? request.synopsis().trim() : null)
        .genre(request.genre().trim().toUpperCase())
        .durationMinutes(request.durationMinutes())
        .rating(request.rating().trim().toUpperCase())
        .releaseDate(request.releaseDate())
        .isActive(request.isActive() != null ? request.isActive() : true)
        .build();

    return MovieResponse.from(movieRepository.save(movie));
  }

  public Page<MovieResponse> findAll(String title, String genre, Boolean isActive, Pageable pageable) {
    String normalizedTitle = StringUtils.hasText(title) ? title.trim() : null;
    String normalizedGenre = StringUtils.hasText(genre) ? genre.trim() : null;
    return movieRepository.searchMovies(normalizedTitle, normalizedGenre, isActive, pageable)
        .map(MovieResponse::from);
  }

  public MovieResponse findById(Long id) {
    return MovieResponse.from(getMovieEntity(id));
  }

  @Transactional
  public MovieResponse update(Long id, MovieRequest request) {
    Movie movie = getMovieEntity(id);
    String title = request.title().trim();

    if (request.releaseDate() != null
        && movieRepository.existsByTitleIgnoreCaseAndReleaseDateAndIdNot(title, request.releaseDate(), id)) {
      throw new DuplicateResourceException(
          "Movie '" + title + "' with release date " + request.releaseDate() + " already exists");
    }

    movie.setTitle(title);
    movie.setSynopsis(StringUtils.hasText(request.synopsis()) ? request.synopsis().trim() : null);
    movie.setGenre(request.genre().trim().toUpperCase());
    movie.setDurationMinutes(request.durationMinutes());
    movie.setRating(request.rating().trim().toUpperCase());
    movie.setReleaseDate(request.releaseDate());
    if (request.isActive() != null) {
      movie.setIsActive(request.isActive());
    }

    return MovieResponse.from(movieRepository.save(movie));
  }

  @Transactional
  public void delete(Long id) {
    Movie movie = getMovieEntity(id);
    movieRepository.delete(movie);
  }

  public Movie getMovieEntity(Long id) {
    return movieRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: " + id));
  }
}
