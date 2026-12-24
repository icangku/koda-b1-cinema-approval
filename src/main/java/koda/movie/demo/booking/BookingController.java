package koda.movie.demo.booking;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

  private final BookingService bookingService;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public BookingResponse create(@Valid @RequestBody CreateBookingRequest request) {
    return bookingService.createBooking(request);
  }

  @GetMapping
  public List<BookingResponse> findMyBookings() {
    return bookingService.findMyBookings();
  }

  @GetMapping("/{id}")
  public BookingResponse findById(@PathVariable Long id) {
    return bookingService.findById(id);
  }

  @PatchMapping("/{id}/cancel")
  public BookingResponse cancel(@PathVariable Long id) {
    return bookingService.cancelBooking(id);
  }
}
