package koda.movie.demo.showtime;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import koda.movie.demo.exception.BadRequestException;
import koda.movie.demo.exception.ResourceNotFoundException;
import koda.movie.demo.exception.ScheduleConflictException;
import koda.movie.demo.movie.Movie;
import koda.movie.demo.movie.MovieService;
import koda.movie.demo.seat.Seat;
import koda.movie.demo.seat.SeatRepository;
import koda.movie.demo.studio.Studio;
import koda.movie.demo.studio.StudioService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShowtimeService {

  private final ShowtimeRepository showtimeRepository;
  private final ShowtimeSeatRepository showtimeSeatRepository;
  private final MovieService movieService;
  private final StudioService studioService;
  private final SeatRepository seatRepository;

  @Transactional
  public ShowtimeResponse create(ShowtimeRequest request) {
    Movie movie = movieService.getMovieEntity(request.movieId());
    if (!Boolean.TRUE.equals(movie.getIsActive())) {
      throw new BadRequestException("Movie id " + movie.getId() + " is not active for scheduling");
    }

    Studio studio = studioService.getStudioEntity(request.studioId());

    OffsetDateTime startTime = request.startTime();
    OffsetDateTime endTime = startTime.plusMinutes(movie.getDurationMinutes());

    if (showtimeRepository.existsOverlappingShowtime(
        studio.getId(), startTime, endTime, ShowtimeStatus.CANCELLED, null)) {
      throw new ScheduleConflictException(
          "Showtime overlaps with an existing schedule in studio id " + studio.getId());
    }

    List<Seat> studioSeats = seatRepository.findByStudioIdOrderByRowLabelAscSeatNumberAsc(studio.getId());
    if (studioSeats.isEmpty()) {
      throw new BadRequestException(
          "Cannot create showtime: studio id " + studio.getId() + " has no seats configured");
    }

    Showtime showtime = Showtime.builder()
        .movie(movie)
        .studio(studio)
        .startTime(startTime)
        .endTime(endTime)
        .price(request.price())
        .status(ShowtimeStatus.SCHEDULED)
        .build();

    long availableCount = 0;
    for (Seat seat : studioSeats) {
      boolean seatAvailable = Boolean.TRUE.equals(seat.getIsAvailable());
      if (seatAvailable) {
        availableCount++;
      }
      ShowtimeSeat showtimeSeat = ShowtimeSeat.builder()
          .seat(seat)
          .status(seatAvailable ? ShowtimeSeatStatus.AVAILABLE : ShowtimeSeatStatus.UNAVAILABLE)
          .price(request.price())
          .build();
      showtime.addShowtimeSeat(showtimeSeat);
    }

    Showtime saved = showtimeRepository.save(showtime);
    return ShowtimeResponse.from(saved, availableCount, studioSeats.size());
  }

  public Page<ShowtimeSummaryResponse> findAll(
      Long movieId,
      Long studioId,
      Long cinemaId,
      ShowtimeStatus status,
      OffsetDateTime fromTime,
      OffsetDateTime toTime,
      Pageable pageable) {
    return showtimeRepository.findShowtimeSummaries(
        movieId, studioId, cinemaId, status, fromTime, toTime, pageable);
  }

  public ShowtimeResponse findById(Long id) {
    Showtime showtime = showtimeRepository.findByIdWithDetails(id)
        .orElseThrow(() -> new ResourceNotFoundException("Showtime not found with id: " + id));
    long availableSeats = showtimeSeatRepository.countByShowtimeIdAndStatus(id, ShowtimeSeatStatus.AVAILABLE);
    long totalSeats = showtimeSeatRepository.countByShowtimeId(id);
    return ShowtimeResponse.from(showtime, availableSeats, totalSeats);
  }

  public List<ShowtimeSeatResponse> findSeatAvailability(Long showtimeId, ShowtimeSeatStatus status) {
    if (!showtimeRepository.existsById(showtimeId)) {
      throw new ResourceNotFoundException("Showtime not found with id: " + showtimeId);
    }
    return showtimeSeatRepository.findSeatAvailability(showtimeId, status);
  }

  @Transactional
  public ShowtimeSeatResponse updateSeatStatus(
      Long showtimeId,
      Long showtimeSeatId,
      ShowtimeSeatStatusRequest request) {
    ShowtimeSeat showtimeSeat = showtimeSeatRepository.findByIdAndShowtimeId(showtimeSeatId, showtimeId)
        .orElseThrow(() -> new ResourceNotFoundException(
            "ShowtimeSeat not found with id: " + showtimeSeatId + " for showtime id: " + showtimeId));

    ShowtimeStatus showtimeStatus = showtimeSeat.getShowtime().getStatus();
    if (showtimeStatus == ShowtimeStatus.CANCELLED || showtimeStatus == ShowtimeStatus.COMPLETED) {
      throw new BadRequestException(
          "Cannot update seat status for a " + showtimeStatus + " showtime");
    }

    showtimeSeat.setStatus(request.status());
    return ShowtimeSeatResponse.from(showtimeSeatRepository.save(showtimeSeat));
  }

  @Transactional
  public ShowtimeResponse cancelShowtime(Long id) {
    Showtime showtime = showtimeRepository.findByIdWithDetails(id)
        .orElseThrow(() -> new ResourceNotFoundException("Showtime not found with id: " + id));
    showtime.setStatus(ShowtimeStatus.CANCELLED);
    Showtime saved = showtimeRepository.save(showtime);
    long availableSeats = showtimeSeatRepository.countByShowtimeIdAndStatus(id, ShowtimeSeatStatus.AVAILABLE);
    long totalSeats = showtimeSeatRepository.countByShowtimeId(id);
    return ShowtimeResponse.from(saved, availableSeats, totalSeats);
  }
}
