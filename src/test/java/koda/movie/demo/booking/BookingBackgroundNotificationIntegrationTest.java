package koda.movie.demo.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;

import koda.movie.demo.auth.models.AppUser;
import koda.movie.demo.auth.repositories.AppUserRepository;
import koda.movie.demo.auth.repositories.RoleRepository;
import koda.movie.demo.cinema.Cinema;
import koda.movie.demo.cinema.CinemaRepository;
import koda.movie.demo.movie.Movie;
import koda.movie.demo.movie.MovieRepository;
import koda.movie.demo.seat.Seat;
import koda.movie.demo.seat.SeatRepository;
import koda.movie.demo.showtime.Showtime;
import koda.movie.demo.showtime.ShowtimeRepository;
import koda.movie.demo.showtime.ShowtimeSeat;
import koda.movie.demo.showtime.ShowtimeSeatRepository;
import koda.movie.demo.showtime.ShowtimeSeatStatus;
import koda.movie.demo.showtime.ShowtimeStatus;
import koda.movie.demo.studio.Studio;
import koda.movie.demo.studio.StudioRepository;

@SpringBootTest
class BookingBackgroundNotificationIntegrationTest {

  private static HttpServer mockServer;
  private static final AtomicInteger postCount = new AtomicInteger(0);
  private static final AtomicInteger getCount = new AtomicInteger(0);
  private static final Map<Long, String> remoteStatuses = new ConcurrentHashMap<>();

  @BeforeAll
  static void startMockNotificationServer() throws IOException {
    mockServer = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
    mockServer.setExecutor(Executors.newCachedThreadPool());
    mockServer.createContext("/notifications", exchange -> {
      String method = exchange.getRequestMethod();
      String path = exchange.getRequestURI().getPath();

      if ("POST".equalsIgnoreCase(method) && "/notifications".equals(path)) {
        postCount.incrementAndGet();
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Long bookingId = ((Number) JsonPath.read(body, "$.bookingId")).longValue();
        remoteStatuses.put(bookingId, "QUEUED");

        try {
          Thread.sleep(2000);
        } catch (InterruptedException ignored) {
          Thread.currentThread().interrupt();
        }

        byte[] resp = "{\"status\":\"QUEUED\"}".getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(202, resp.length);
        try (OutputStream os = exchange.getResponseBody()) {
          os.write(resp);
        }
        return;
      }

      if ("GET".equalsIgnoreCase(method) && path.startsWith("/notifications/")) {
        getCount.incrementAndGet();
        long bookingId = Long.parseLong(path.substring("/notifications/".length()));
        String status = remoteStatuses.get(bookingId);
        if (status == null) {
          exchange.sendResponseHeaders(404, -1);
          exchange.close();
          return;
        }
        byte[] resp = ("{\"status\":\"" + status + "\"}").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, resp.length);
        try (OutputStream os = exchange.getResponseBody()) {
          os.write(resp);
        }
        return;
      }

      exchange.sendResponseHeaders(404, -1);
      exchange.close();
    });
    mockServer.start();
  }

  @AfterAll
  static void stopMockNotificationServer() {
    if (mockServer != null) {
      mockServer.stop(0);
    }
  }

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("cinema.notification.enabled", () -> "true");
    registry.add("cinema.notification.base-url", () -> "http://localhost:" + mockServer.getAddress().getPort());
    registry.add("cinema.notification.connect-timeout-ms", () -> "500");
    registry.add("cinema.notification.read-timeout-ms", () -> "700");
    registry.add("cinema.notification.reconcile-delay-ms", () -> "1500");
  }

  @Autowired
  private WebApplicationContext context;

  @Autowired
  private AppUserRepository appUserRepository;

  @Autowired
  private RoleRepository roleRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private CinemaRepository cinemaRepository;

  @Autowired
  private StudioRepository studioRepository;

  @Autowired
  private SeatRepository seatRepository;

  @Autowired
  private MovieRepository movieRepository;

  @Autowired
  private ShowtimeRepository showtimeRepository;

  @Autowired
  private ShowtimeSeatRepository showtimeSeatRepository;

  @Autowired
  private BookingRepository bookingRepository;

  @Autowired
  private BookingNotificationRepository bookingNotificationRepository;

  private MockMvc mockMvc;
  private String customerToken;
  private Showtime showtime;
  private ShowtimeSeat seat1;

  @BeforeEach
  void setUp() throws Exception {
    postCount.set(0);
    getCount.set(0);
    remoteStatuses.clear();

    mockMvc = MockMvcBuilders.webAppContextSetup(context)
        .apply(springSecurity())
        .build();

    customerToken = createCustomerAndLogin();

    Cinema cinema = cinemaRepository.save(Cinema.builder()
        .name("Bg Cinema " + UUID.randomUUID())
        .city("Jakarta")
        .address("Jl. Bg No. 1")
        .build());

    Studio studio = studioRepository.save(Studio.builder()
        .cinema(cinema)
        .name("Studio Bg")
        .studioType("REGULAR")
        .capacity(30)
        .build());

    Seat rawSeat = seatRepository.save(Seat.builder()
        .studio(studio)
        .seatNumber("B1")
        .rowLabel("B")
        .seatType("REGULAR")
        .isAvailable(true)
        .build());

    Movie movie = movieRepository.save(Movie.builder()
        .title("Bg Movie " + UUID.randomUUID())
        .synopsis("Synopsis")
        .genre("ACTION")
        .durationMinutes(110)
        .rating("PG-13")
        .releaseDate(java.time.LocalDate.of(2025, 3, 1))
        .isActive(true)
        .build());

    showtime = Showtime.builder()
        .movie(movie)
        .studio(studio)
        .startTime(OffsetDateTime.now().plusDays(1))
        .endTime(OffsetDateTime.now().plusDays(1).plusHours(2))
        .price(new BigDecimal("75000.00"))
        .status(ShowtimeStatus.SCHEDULED)
        .build();

    seat1 = ShowtimeSeat.builder()
        .seat(rawSeat)
        .status(ShowtimeSeatStatus.AVAILABLE)
        .price(new BigDecimal("75000.00"))
        .build();

    showtime.addShowtimeSeat(seat1);
    showtime = showtimeRepository.saveAndFlush(showtime);
  }

  private String createCustomerAndLogin() throws Exception {
    String email = "bg-customer-" + UUID.randomUUID() + "@kodacinema.com";
    String password = "Password123!";
    var role = roleRepository.findById("CUSTOMER").orElseThrow();
    appUserRepository.saveAndFlush(new AppUser(email, passwordEncoder.encode(password), role));

    String loginPayload = """
        {
          "email": "%s",
          "password": "%s"
        }
        """.formatted(email, password);

    String response = mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(loginPayload))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString();

    return JsonPath.read(response, "$.accessToken");
  }

  @Test
  void asyncTimeoutMarksUnknownThenScheduledReconcilesToQueuedWithSinglePostAndSeatHeld() throws Exception {
    String bookingPayload = """
        {
          "showtimeId": %d,
          "showtimeSeatIds": [%d]
        }
        """.formatted(showtime.getId(), seat1.getId());

    String bookingJson = mockMvc.perform(post("/api/bookings")
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(bookingPayload))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
        .andReturn()
        .getResponse()
        .getContentAsString();

    Long bookingId = ((Number) JsonPath.read(bookingJson, "$.id")).longValue();

    // Wait for @Async worker to hit 700ms read timeout (marking UNKNOWN)
    // and for @Scheduled job to reconcile UNKNOWN -> QUEUED via GET
    awaitCondition(Duration.ofSeconds(6), () ->
        bookingNotificationRepository.findByBookingIdAndEventType(bookingId, "BOOKING_HELD")
            .map(n -> n.getStatus() == BookingNotificationStatus.QUEUED)
            .orElse(false));

    BookingNotification finalNotification = bookingNotificationRepository
        .findByBookingIdAndEventType(bookingId, "BOOKING_HELD")
        .orElseThrow();

    assertThat(finalNotification.getStatus()).isEqualTo(BookingNotificationStatus.QUEUED);
    assertThat(finalNotification.getAttemptCount()).isEqualTo(1);
    assertThat(postCount.get()).isEqualTo(1);
    assertThat(getCount.get()).isGreaterThanOrEqualTo(1);

    assertThat(showtimeSeatRepository.findById(seat1.getId()).orElseThrow().getStatus())
        .isEqualTo(ShowtimeSeatStatus.HELD);
    assertThat(bookingRepository.findById(bookingId).orElseThrow().getStatus())
        .isEqualTo(BookingStatus.PENDING_PAYMENT);
  }

  private void awaitCondition(Duration timeout, BooleanSupplier condition) throws InterruptedException {
    Instant deadline = Instant.now().plus(timeout);
    while (Instant.now().isBefore(deadline)) {
      if (condition.getAsBoolean()) {
        return;
      }
      Thread.sleep(100);
    }
    assertThat(condition.getAsBoolean()).isTrue();
  }
}
