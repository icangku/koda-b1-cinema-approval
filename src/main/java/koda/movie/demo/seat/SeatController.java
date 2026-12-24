package koda.movie.demo.seat;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/studios/{studioId}/seats")
@RequiredArgsConstructor
public class SeatController {

  private final SeatService seatService;

  @PostMapping
  public ResponseEntity<SeatResponse> createForStudio(
      @PathVariable Long studioId,
      @Valid @RequestBody SeatRequest request) {
    SeatResponse created = seatService.createForStudio(studioId, request);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
        .path("/{id}")
        .buildAndExpand(created.id())
        .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @GetMapping
  public ResponseEntity<List<SeatResponse>> findByStudio(
      @PathVariable Long studioId,
      @RequestParam(required = false) String seatType,
      @RequestParam(required = false) Boolean isAvailable) {
    return ResponseEntity.ok(seatService.findByStudio(studioId, seatType, isAvailable));
  }
}