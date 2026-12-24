package koda.movie.demo.showtime;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/showtimes")
@RequiredArgsConstructor
public class ShowtimeController {

  private final ShowtimeService showtimeService;

  @PostMapping
  public ResponseEntity<ShowtimeResponse> create(@Valid @RequestBody ShowtimeRequest request) {
    ShowtimeResponse created = showtimeService.create(request);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
        .path("/{id}")
        .buildAndExpand(created.id())
        .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @GetMapping
  public ResponseEntity<Page<ShowtimeSummaryResponse>> findAll(
      @RequestParam(required = false) Long movieId,
      @RequestParam(required = false) Long studioId,
      @RequestParam(required = false) Long cinemaId,
      @RequestParam(required = false) ShowtimeStatus status,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fromTime,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime toTime,
      @PageableDefault(size = 10, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
    return ResponseEntity.ok(
        showtimeService.findAll(movieId, studioId, cinemaId, status, fromTime, toTime, pageable));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ShowtimeResponse> findById(@PathVariable Long id) {
    return ResponseEntity.ok(showtimeService.findById(id));
  }

  @GetMapping("/{id}/seats")
  public ResponseEntity<List<ShowtimeSeatResponse>> findSeatAvailability(
      @PathVariable Long id,
      @RequestParam(required = false) ShowtimeSeatStatus status) {
    return ResponseEntity.ok(showtimeService.findSeatAvailability(id, status));
  }

  @PatchMapping("/{showtimeId}/seats/{showtimeSeatId}")
  public ResponseEntity<ShowtimeSeatResponse> updateSeatStatus(
      @PathVariable Long showtimeId,
      @PathVariable Long showtimeSeatId,
      @Valid @RequestBody ShowtimeSeatStatusRequest request) {
    return ResponseEntity.ok(showtimeService.updateSeatStatus(showtimeId, showtimeSeatId, request));
  }

  @PatchMapping("/{id}/cancel")
  public ResponseEntity<ShowtimeResponse> cancel(@PathVariable Long id) {
    return ResponseEntity.ok(showtimeService.cancelShowtime(id));
  }
}
