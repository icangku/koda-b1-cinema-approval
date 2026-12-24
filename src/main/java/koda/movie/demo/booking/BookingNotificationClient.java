package koda.movie.demo.booking;

import java.time.Duration;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class BookingNotificationClient {

  private final RestClient restClient;

  public BookingNotificationClient(BookingNotificationProperties properties) {
    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(Duration.ofMillis(properties.connectTimeoutMs()));
    requestFactory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));

    this.restClient = RestClient.builder()
        .baseUrl(properties.baseUrl())
        .requestFactory(requestFactory)
        .build();
  }

  public void sendBookingHeld(NotificationPayload payload) {
    restClient.post()
        .uri("/notifications")
        .contentType(MediaType.APPLICATION_JSON)
        .body(payload)
        .retrieve()
        .toBodilessEntity();
  }

  public NotificationStatusResponse getStatus(Long bookingId) {
    return restClient.get()
        .uri("/notifications/{bookingId}", bookingId)
        .retrieve()
        .body(NotificationStatusResponse.class);
  }

  public record NotificationPayload(
      Long bookingId,
      String eventType) {
  }

  public record NotificationStatusResponse(String status) {
  }
}
