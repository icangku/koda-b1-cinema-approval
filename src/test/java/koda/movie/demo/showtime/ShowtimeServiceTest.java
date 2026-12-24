package koda.movie.demo.showtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import koda.movie.demo.cinema.Cinema;
import koda.movie.demo.exception.BadRequestException;
import koda.movie.demo.exception.ScheduleConflictException;
import koda.movie.demo.movie.Movie;
import koda.movie.demo.movie.MovieService;
import koda.movie.demo.seat.Seat;
import koda.movie.demo.seat.SeatRepository;
import koda.movie.demo.studio.Studio;
import koda.movie.demo.studio.StudioService;

@ExtendWith(MockitoExtension.class)
class ShowtimeServiceTest {

  @Mock
  private ShowtimeRepository showtimeRepository;

  @Mock
  private ShowtimeSeatRepository showtimeSeatRepository;

  @Mock
  private MovieService movieService;

  @Mock
  private StudioService studioService;

  @Mock
  private SeatRepository seatRepository;

  @InjectMocks
  private ShowtimeService showtimeService;

  @Test
  void create_whenValidAndNoConflict_shouldSaveShowtimeAndGenerateSeatInventory() {
    Cinema cinema = Cinema.builder().id(1L).name("Koda Cinema").city("Jakarta").address("Jl. Thamrin").build();
    Studio studio = Studio.builder().id(1L).cinema(cinema).name("Studio 1").studioType("IMAX").capacity(100).build();
    Movie movie = Movie.builder()
        .id(1L)
        .title("Interstellar")
        .genre("SCI_FI")
        .durationMinutes(120)
        .rating("PG-13")
        .isActive(true)
        .build();

    Seat seat1 = Seat.builder().id(10L).studio(studio).seatNumber("A1").rowLabel("A").isAvailable(true).build();
    Seat seat2 = Seat.builder().id(11L).studio(studio).seatNumber("A2").rowLabel("A").isAvailable(false).build();

    OffsetDateTime startTime = OffsetDateTime.of(2026, 12, 20, 14, 0, 0, 0, ZoneOffset.ofHours(7));
    OffsetDateTime expectedEndTime = startTime.plusMinutes(120);
    ShowtimeRequest request = new ShowtimeRequest(1L, 1L, startTime, new BigDecimal("50000.00"));

    when(movieService.getMovieEntity(1L)).thenReturn(movie);
    when(studioService.getStudioEntity(1L)).thenReturn(studio);
    when(showtimeRepository.existsOverlappingShowtime(
        eq(1L), eq(startTime), eq(expectedEndTime), eq(ShowtimeStatus.CANCELLED), isNull()))
        .thenReturn(false);
    when(seatRepository.findByStudioIdOrderByRowLabelAscSeatNumberAsc(1L)).thenReturn(List.of(seat1, seat2));
    when(showtimeRepository.save(any(Showtime.class))).thenAnswer(inv -> {
      Showtime s = inv.getArgument(0);
      s.setId(99L);
      return s;
    });

    ShowtimeResponse response = showtimeService.create(request);

    assertEquals(99L, response.id());
    assertEquals(expectedEndTime, response.endTime());
    assertEquals(1L, response.availableSeats());
    assertEquals(2L, response.totalSeats());
    assertEquals(ShowtimeStatus.SCHEDULED, response.status());
    verify(showtimeRepository).save(any(Showtime.class));
  }

  @Test
  void create_whenScheduleOverlaps_shouldThrowScheduleConflictException() {
    Studio studio = Studio.builder().id(1L).name("Studio 1").build();
    Movie movie = Movie.builder().id(1L).title("Interstellar").durationMinutes(120).isActive(true).build();

    OffsetDateTime startTime = OffsetDateTime.of(2026, 12, 20, 14, 0, 0, 0, ZoneOffset.ofHours(7));
    OffsetDateTime expectedEndTime = startTime.plusMinutes(120);
    ShowtimeRequest request = new ShowtimeRequest(1L, 1L, startTime, new BigDecimal("50000.00"));

    when(movieService.getMovieEntity(1L)).thenReturn(movie);
    when(studioService.getStudioEntity(1L)).thenReturn(studio);
    when(showtimeRepository.existsOverlappingShowtime(
        eq(1L), eq(startTime), eq(expectedEndTime), eq(ShowtimeStatus.CANCELLED), isNull()))
        .thenReturn(true);

    assertThrows(ScheduleConflictException.class, () -> showtimeService.create(request));
    verify(showtimeRepository, never()).save(any());
  }

  @Test
  void create_whenMovieIsInactive_shouldThrowBadRequestException() {
    Movie movie = Movie.builder().id(1L).title("Old Movie").durationMinutes(100).isActive(false).build();
    OffsetDateTime startTime = OffsetDateTime.of(2026, 12, 20, 14, 0, 0, 0, ZoneOffset.ofHours(7));
    ShowtimeRequest request = new ShowtimeRequest(1L, 1L, startTime, new BigDecimal("50000.00"));

    when(movieService.getMovieEntity(1L)).thenReturn(movie);

    assertThrows(BadRequestException.class, () -> showtimeService.create(request));
    verify(showtimeRepository, never()).save(any());
  }

  @Test
  void create_whenStudioHasNoSeats_shouldThrowBadRequestException() {
    Studio studio = Studio.builder().id(1L).name("Studio 1").build();
    Movie movie = Movie.builder().id(1L).title("Interstellar").durationMinutes(120).isActive(true).build();

    OffsetDateTime startTime = OffsetDateTime.of(2026, 12, 20, 14, 0, 0, 0, ZoneOffset.ofHours(7));
    OffsetDateTime expectedEndTime = startTime.plusMinutes(120);
    ShowtimeRequest request = new ShowtimeRequest(1L, 1L, startTime, new BigDecimal("50000.00"));

    when(movieService.getMovieEntity(1L)).thenReturn(movie);
    when(studioService.getStudioEntity(1L)).thenReturn(studio);
    when(showtimeRepository.existsOverlappingShowtime(
        eq(1L), eq(startTime), eq(expectedEndTime), eq(ShowtimeStatus.CANCELLED), isNull()))
        .thenReturn(false);
    when(seatRepository.findByStudioIdOrderByRowLabelAscSeatNumberAsc(1L)).thenReturn(List.of());

    assertThrows(BadRequestException.class, () -> showtimeService.create(request));
    verify(showtimeRepository, never()).save(any());
  }
}
