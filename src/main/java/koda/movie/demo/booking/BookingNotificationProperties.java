package koda.movie.demo.booking;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cinema.notification")
public record BookingNotificationProperties(
    boolean enabled,
    String baseUrl,
    long connectTimeoutMs,
    long readTimeoutMs,
    long reconcileDelayMs) {
}
