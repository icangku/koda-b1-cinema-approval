package koda.movie.demo.seat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import koda.movie.demo.cinema.Cinema;
import koda.movie.demo.exception.DuplicateResourceException;
import koda.movie.demo.studio.Studio;
import koda.movie.demo.studio.StudioService;

@ExtendWith(MockitoExtension.class)
class SeatServiceTest {

  @Mock
  private SeatRepository seatRepository;

  @Mock
  private StudioService studioService;

  @InjectMocks
  private SeatService seatService;

  @Test
  void createForStudio_whenSeatNumberIsUnique_shouldSaveAndReturnSeat() {
    // Arrange
    Cinema cinema = Cinema.builder().id(1L).name("Koda Cinema").city("Jakarta").address("Jl. Thamrin").build();
    Studio studio = Studio.builder().id(1L).cinema(cinema).name("Studio 1").studioType("IMAX").capacity(100).build();
    SeatRequest request = new SeatRequest("b2", "b", "vip", true);

    when(studioService.getStudioEntity(1L)).thenReturn(studio);
    when(seatRepository.existsByStudioIdAndSeatNumberIgnoreCase(1L, "B2")).thenReturn(false);
    when(seatRepository.save(any(Seat.class))).thenAnswer(inv -> {
      Seat s = inv.getArgument(0);
      s.setId(10L);
      return s;
    });

    // Act
    SeatResponse response = seatService.createForStudio(1L, request);

    // Assert
    assertEquals(10L, response.id());
    assertEquals("B2", response.seatNumber());
    assertEquals("VIP", response.seatType());
    verify(seatRepository).save(any(Seat.class));
  }

  @Test
  void createForStudio_whenSeatNumberAlreadyExistsInSameStudio_shouldThrowDuplicateException() {
    // Arrange
    Studio studio = Studio.builder().id(1L).name("Studio 1").build();
    SeatRequest request = new SeatRequest("A1", "A", "REGULAR", true);

    when(studioService.getStudioEntity(1L)).thenReturn(studio);
    when(seatRepository.existsByStudioIdAndSeatNumberIgnoreCase(1L, "A1")).thenReturn(true);

    // Act & Assert
    assertThrows(DuplicateResourceException.class, () -> seatService.createForStudio(1L, request));
    verify(seatRepository, never()).save(any());
  }
}