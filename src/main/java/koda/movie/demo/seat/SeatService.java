package koda.movie.demo.seat;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import koda.movie.demo.exception.DuplicateResourceException;
import koda.movie.demo.studio.Studio;
import koda.movie.demo.studio.StudioService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SeatService {

  private final SeatRepository seatRepository;
  private final StudioService studioService;

  @Transactional
  public SeatResponse createForStudio(Long studioId, SeatRequest request) {
    Studio studio = studioService.getStudioEntity(studioId);
    String seatNumber = request.seatNumber().trim().toUpperCase();

    // Validasi bisnis + didukung UNIQUE constraint (studio_id, seat_number) di DB
    if (seatRepository.existsByStudioIdAndSeatNumberIgnoreCase(studioId, seatNumber)) {
      throw new DuplicateResourceException(
          "Seat '" + seatNumber + "' already exists in studio id " + studioId);
    }

    Seat seat = Seat.builder()
        .seatNumber(seatNumber)
        .rowLabel(request.rowLabel().trim().toUpperCase())
        .seatType(StringUtils.hasText(request.seatType()) ? request.seatType().trim().toUpperCase() : "REGULAR")
        .isAvailable(request.isAvailable() != null ? request.isAvailable() : true)
        .build();

    studio.addSeat(seat);
    Seat saved = seatRepository.save(seat);
    return SeatResponse.from(saved);
  }

  public List<SeatResponse> findByStudio(Long studioId, String seatType, Boolean isAvailable) {
    // Pastikan Studio ada dulu (lempar 404 jika tidak ditemukan)
    studioService.getStudioEntity(studioId);

    boolean hasType = StringUtils.hasText(seatType);
    boolean hasAvailability = isAvailable != null;

    List<Seat> seats;
    if (hasType && hasAvailability) {
      seats = seatRepository.findByStudioIdAndSeatTypeIgnoreCaseAndIsAvailableOrderByRowLabelAscSeatNumberAsc(
          studioId, seatType.trim(), isAvailable);
    } else if (hasType) {
      seats = seatRepository.findByStudioIdAndSeatTypeIgnoreCaseOrderByRowLabelAscSeatNumberAsc(
          studioId, seatType.trim());
    } else if (hasAvailability) {
      seats = seatRepository.findByStudioIdAndIsAvailableOrderByRowLabelAscSeatNumberAsc(
          studioId, isAvailable);
    } else {
      seats = seatRepository.findByStudioIdOrderByRowLabelAscSeatNumberAsc(studioId);
    }

    return seats.stream().map(SeatResponse::from).toList();
  }
}