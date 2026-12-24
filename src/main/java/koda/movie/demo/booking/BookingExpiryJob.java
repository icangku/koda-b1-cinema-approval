package koda.movie.demo.booking;

import java.time.OffsetDateTime;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@ConditionalOnProperty(name = "cinema.booking.job-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class BookingExpiryJob {

  private final BookingRepository bookingRepository;
  private final BookingExpiryService expiryService;

  @Scheduled(fixedDelayString = "${cinema.booking.expiry-delay-ms:15000}")
  public void runBatch() {
    var dueIds = bookingRepository.findDueIds(
        BookingStatus.PENDING_PAYMENT,
        OffsetDateTime.now(),
        PageRequest.of(0, 50));
    for (Long id : dueIds) {
      try {
        expiryService.expireOne(id);
      } catch (RuntimeException ex) {
        log.error("Failed to expire booking id={}", id, ex);
      }
    }
  }
}
