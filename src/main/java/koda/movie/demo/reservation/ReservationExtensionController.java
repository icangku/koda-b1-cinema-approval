package koda.movie.demo.reservation;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/reservations/{reservationId}/extension")
@RequiredArgsConstructor
public class ReservationExtensionController {

  private final ReservationExtensionService services;

  @PostMapping
  public ResponseEntity<ExtensionResponse> submit(
      @PathVariable("reservationId") @Positive long reservationId,
      @Valid @RequestBody ExtensionRequest request) {
    ExtensionResponse result = services.submit(reservationId, request);
    URI location = URI.create("/api/v1/reservations/" + reservationId + "/extension");
    return ResponseEntity.created(location).body(result);
  }

  @GetMapping
  public ResponseEntity<ExtensionResponse> findMine(
      @PathVariable("reservationId") @Positive long reservationId) {
    return ResponseEntity.ok(services.findMine(reservationId));
  }
}
