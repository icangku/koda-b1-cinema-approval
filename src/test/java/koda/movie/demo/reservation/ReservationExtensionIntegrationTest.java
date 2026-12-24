package koda.movie.demo.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import jakarta.persistence.EntityManager;
import koda.movie.demo.auth.models.AppUser;
import koda.movie.demo.auth.repositories.AppUserRepository;
import koda.movie.demo.auth.repositories.RoleRepository;
import koda.movie.demo.booking.Booking;
import koda.movie.demo.booking.BookingRepository;
import koda.movie.demo.booking.BookingStatus;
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
@Transactional
class ReservationExtensionIntegrationTest {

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
  private ExtensionRepository extensionRepository;

  @Autowired
  private EntityManager entityManager;

  private MockMvc mockMvc;
  private String customerToken;
  private String otherCustomerToken;
  private String cinemaAdminToken;
  private Showtime showtime;
  private ShowtimeSeat seat1;

  @BeforeEach
  void setUp() throws Exception {
    mockMvc = MockMvcBuilders.webAppContextSetup(context)
        .apply(springSecurity())
        .build();

    customerToken = createUserAndLogin("CUSTOMER");
    otherCustomerToken = createUserAndLogin("CUSTOMER");
    cinemaAdminToken = createUserAndLogin("CINEMA_ADMIN");

    Cinema cinema = cinemaRepository.save(Cinema.builder()
        .name("Extension Cinema " + UUID.randomUUID())
        .city("Jakarta")
        .address("Jl. Extension No. 1")
        .build());

    Studio studio = studioRepository.save(Studio.builder()
        .cinema(cinema)
        .name("Studio Ext")
        .studioType("REGULAR")
        .capacity(40)
        .build());

    Seat rawSeat1 = seatRepository.save(Seat.builder()
        .studio(studio)
        .seatNumber("E1")
        .rowLabel("E")
        .seatType("REGULAR")
        .isAvailable(true)
        .build());

    Movie movie = movieRepository.save(Movie.builder()
        .title("Extension Movie " + UUID.randomUUID())
        .synopsis("Synopsis")
        .genre("DRAMA")
        .durationMinutes(110)
        .rating("PG-13")
        .releaseDate(LocalDate.of(2025, 1, 1))
        .isActive(true)
        .build());

    showtime = Showtime.builder()
        .movie(movie)
        .studio(studio)
        .startTime(OffsetDateTime.now().plusDays(1))
        .endTime(OffsetDateTime.now().plusDays(1).plusHours(2))
        .price(new BigDecimal("50000.00"))
        .status(ShowtimeStatus.SCHEDULED)
        .build();

    seat1 = ShowtimeSeat.builder()
        .seat(rawSeat1)
        .status(ShowtimeSeatStatus.AVAILABLE)
        .price(new BigDecimal("50000.00"))
        .build();

    showtime.addShowtimeSeat(seat1);
    showtime = showtimeRepository.saveAndFlush(showtime);
  }

  private String createUserAndLogin(String roleCode) throws Exception {
    String email = roleCode.toLowerCase() + "-" + UUID.randomUUID() + "@kodacinema.com";
    String password = "Password123!";
    var role = roleRepository.findById(roleCode).orElseThrow();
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

  private Long createCustomerBooking() throws Exception {
    String payload = """
        {
          "showtimeId": %d,
          "showtimeSeatIds": [%d]
        }
        """.formatted(showtime.getId(), seat1.getId());

    String response = mockMvc.perform(post("/api/bookings")
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(payload))
        .andExpect(status().isCreated())
        .andReturn()
        .getResponse()
        .getContentAsString();

    return ((Number) JsonPath.read(response, "$.id")).longValue();
  }

  @Test
  void submitExtensionCreatesPendingWithoutChangingDeadlineOrSeatStatus() throws Exception {
    Long reservationId = createCustomerBooking();
    Booking before = bookingRepository.findById(reservationId).orElseThrow();
    OffsetDateTime originalExpiresAt = before.getExpiresAt();

    String extPayload = """
        {
          "reason": "Menunggu konfirmasi transfer bank"
        }
        """;

    mockMvc.perform(post("/api/v1/reservations/{reservationId}/extension", reservationId)
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(extPayload))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/api/v1/reservations/" + reservationId + "/extension"))
        .andExpect(jsonPath("$.reservationId").value(reservationId))
        .andExpect(jsonPath("$.status").value("PENDING"))
        .andExpect(jsonPath("$.reservationStatus").value("PENDING_PAYMENT"))
        .andExpect(jsonPath("$.requestReason").value("Menunggu konfirmasi transfer bank"));

    mockMvc.perform(get("/api/v1/reservations/{reservationId}/extension", reservationId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.reservationId").value(reservationId))
        .andExpect(jsonPath("$.status").value("PENDING"));

    entityManager.flush();
    entityManager.clear();

    Booking after = bookingRepository.findById(reservationId).orElseThrow();
    ReservationExtension savedExt = extensionRepository.findByReservationId(reservationId).orElseThrow();
    assertThat(after.getExpiresAt().toInstant())
        .isEqualTo(savedExt.getOriginalExpiresAt().toInstant());
    assertThat(after.getExpiresAt().toInstant().truncatedTo(ChronoUnit.MILLIS))
        .isEqualTo(originalExpiresAt.toInstant().truncatedTo(ChronoUnit.MILLIS));
    assertThat(after.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);

    ShowtimeSeat updatedSeat = showtimeSeatRepository.findById(seat1.getId()).orElseThrow();
    assertThat(updatedSeat.getStatus()).isEqualTo(ShowtimeSeatStatus.HELD);

    assertThat(savedExt.getStatus()).isEqualTo(ExtensionStatus.PENDING);
    assertThat(savedExt.getReservation().getId()).isEqualTo(reservationId);
  }

  @Test
  void submitSecondExtensionReturns409Conflict() throws Exception {
    Long reservationId = createCustomerBooking();
    String extPayload = """
        {
          "reason": "Butuh waktu tambahan"
        }
        """;

    mockMvc.perform(post("/api/v1/reservations/{reservationId}/extension", reservationId)
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(extPayload))
        .andExpect(status().isCreated());

    mockMvc.perform(post("/api/v1/reservations/{reservationId}/extension", reservationId)
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(extPayload))
        .andExpect(status().isConflict());
  }

  @Test
  void submitExtensionValidatesOwnershipAndRole() throws Exception {
    Long reservationId = createCustomerBooking();
    String extPayload = """
        {
          "reason": "Coba ajukan untuk booking orang lain"
        }
        """;

    mockMvc.perform(post("/api/v1/reservations/{reservationId}/extension", reservationId)
            .header("Authorization", "Bearer " + otherCustomerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(extPayload))
        .andExpect(status().isNotFound());

    mockMvc.perform(post("/api/v1/reservations/{reservationId}/extension", reservationId)
            .header("Authorization", "Bearer " + cinemaAdminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(extPayload))
        .andExpect(status().isForbidden());
  }

  @Test
  void submitExtensionRejectsCancelledOrExpiredBookingWith409() throws Exception {
    Long cancelledBookingId = createCustomerBooking();
    mockMvc.perform(patch("/api/bookings/{id}/cancel", cancelledBookingId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk());

    String extPayload = """
        {
          "reason": "Perpanjangan booking yang sudah batal"
        }
        """;

    mockMvc.perform(post("/api/v1/reservations/{reservationId}/extension", cancelledBookingId)
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(extPayload))
        .andExpect(status().isConflict());

    Long expiredBookingId = createCustomerBooking();
    Booking expiredBooking = bookingRepository.findById(expiredBookingId).orElseThrow();
    expiredBooking.setExpiresAt(OffsetDateTime.now().minusMinutes(1));
    bookingRepository.saveAndFlush(expiredBooking);

    mockMvc.perform(post("/api/v1/reservations/{reservationId}/extension", expiredBookingId)
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(extPayload))
        .andExpect(status().isConflict());
  }
}
