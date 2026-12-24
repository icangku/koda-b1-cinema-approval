package koda.movie.demo.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import jakarta.persistence.EntityManager;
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
@Transactional
class BookingIntegrationTest {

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
  private BookingExpiryService bookingExpiryService;

  @Autowired
  private EntityManager entityManager;

  private MockMvc mockMvc;

  private String customerToken;
  private Long customerUserId;
  private String otherCustomerToken;
  private String cinemaAdminToken;
  private String superAdminToken;

  private Showtime showtime;
  private ShowtimeSeat seat1;
  private ShowtimeSeat seat2;

  @BeforeEach
  void setUp() throws Exception {
    mockMvc = MockMvcBuilders.webAppContextSetup(context)
        .apply(springSecurity())
        .build();

    customerToken = createUserAndLogin("CUSTOMER");
    otherCustomerToken = createUserAndLogin("CUSTOMER");
    cinemaAdminToken = createUserAndLogin("CINEMA_ADMIN");
    superAdminToken = createUserAndLogin("SUPER_ADMIN");

    Cinema cinema = cinemaRepository.save(Cinema.builder()
        .name("Test Cinema " + UUID.randomUUID())
        .city("Jakarta")
        .address("Jl. Test No. 1")
        .build());

    Studio studio = studioRepository.save(Studio.builder()
        .cinema(cinema)
        .name("Studio Test")
        .studioType("IMAX")
        .capacity(50)
        .build());

    Seat rawSeat1 = seatRepository.save(Seat.builder()
        .studio(studio)
        .seatNumber("T1")
        .rowLabel("T")
        .seatType("VIP")
        .isAvailable(true)
        .build());

    Seat rawSeat2 = seatRepository.save(Seat.builder()
        .studio(studio)
        .seatNumber("T2")
        .rowLabel("T")
        .seatType("VIP")
        .isAvailable(true)
        .build());

    Movie movie = movieRepository.save(Movie.builder()
        .title("Test Movie " + UUID.randomUUID())
        .synopsis("Synopsis")
        .genre("ACTION")
        .durationMinutes(120)
        .rating("PG-13")
        .releaseDate(java.time.LocalDate.of(2025, 1, 1))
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
        .seat(rawSeat1)
        .status(ShowtimeSeatStatus.AVAILABLE)
        .price(new BigDecimal("75000.00"))
        .build();
    seat2 = ShowtimeSeat.builder()
        .seat(rawSeat2)
        .status(ShowtimeSeatStatus.AVAILABLE)
        .price(new BigDecimal("75000.00"))
        .build();

    showtime.addShowtimeSeat(seat1);
    showtime.addShowtimeSeat(seat2);
    showtime = showtimeRepository.saveAndFlush(showtime);
  }

  private String createUserAndLogin(String roleCode) throws Exception {
    String email = roleCode.toLowerCase() + "-" + UUID.randomUUID() + "@kodacinema.com";
    String password = "Password123!";
    var role = roleRepository.findById(roleCode).orElseThrow();
    var user = appUserRepository.saveAndFlush(new AppUser(email, passwordEncoder.encode(password), role));
    if ("CUSTOMER".equals(roleCode) && customerUserId == null) {
      customerUserId = user.getId();
    }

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
  void roleBasedAccessControlEnforcedOnEndpoints() throws Exception {
    String cinemaPayload = """
        {
          "name": "RBAC Cinema %s",
          "city": "Jakarta",
          "address": "Jl. RBAC No. 1"
        }
        """.formatted(UUID.randomUUID());

    // CUSTOMER cannot create cinema
    mockMvc.perform(post("/api/cinemas")
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(cinemaPayload))
        .andExpect(status().isForbidden());

    // CINEMA_ADMIN cannot create cinema (SUPER_ADMIN only)
    mockMvc.perform(post("/api/cinemas")
            .header("Authorization", "Bearer " + cinemaAdminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(cinemaPayload))
        .andExpect(status().isForbidden());

    // SUPER_ADMIN can create cinema
    mockMvc.perform(post("/api/cinemas")
            .header("Authorization", "Bearer " + superAdminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(cinemaPayload))
        .andExpect(status().isCreated());

    String moviePayload = """
        {
          "title": "Admin Movie %s",
          "synopsis": "Action movie",
          "genre": "ACTION",
          "durationMinutes": 110,
          "rating": "PG-13",
          "releaseDate": "2025-05-01",
          "isActive": true
        }
        """.formatted(UUID.randomUUID());

    // CUSTOMER cannot create movie
    mockMvc.perform(post("/api/movies")
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(moviePayload))
        .andExpect(status().isForbidden());

    // CINEMA_ADMIN can create movie
    mockMvc.perform(post("/api/movies")
            .header("Authorization", "Bearer " + cinemaAdminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(moviePayload))
        .andExpect(status().isCreated());
  }

  @Test
  void createMultiSeatBookingPreventsDoubleBookingAndValidatesOwnership() throws Exception {
    String bookingPayload = """
        {
          "showtimeId": %d,
          "showtimeSeatIds": [%d, %d]
        }
        """.formatted(showtime.getId(), seat1.getId(), seat2.getId());

    String bookingJson = mockMvc.perform(post("/api/bookings")
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(bookingPayload))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
        .andExpect(jsonPath("$.totalAmount").value(150000.00))
        .andExpect(jsonPath("$.items.length()").value(2))
        .andReturn()
        .getResponse()
        .getContentAsString();

    Long bookingId = ((Number) JsonPath.read(bookingJson, "$.id")).longValue();

    // Verify seats are HELD
    assertThat(showtimeSeatRepository.findById(seat1.getId()).orElseThrow().getStatus())
        .isEqualTo(ShowtimeSeatStatus.HELD);
    assertThat(showtimeSeatRepository.findById(seat2.getId()).orElseThrow().getStatus())
        .isEqualTo(ShowtimeSeatStatus.HELD);

    // Double booking attempt by another customer returns 409 Conflict
    String conflictPayload = """
        {
          "showtimeId": %d,
          "showtimeSeatIds": [%d]
        }
        """.formatted(showtime.getId(), seat1.getId());

    mockMvc.perform(post("/api/bookings")
            .header("Authorization", "Bearer " + otherCustomerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(conflictPayload))
        .andExpect(status().isConflict());

    // Resource ownership validation: other customer cannot view or cancel this booking
    mockMvc.perform(get("/api/bookings/" + bookingId)
            .header("Authorization", "Bearer " + otherCustomerToken))
        .andExpect(status().isForbidden());

    mockMvc.perform(patch("/api/bookings/" + bookingId + "/cancel")
            .header("Authorization", "Bearer " + otherCustomerToken))
        .andExpect(status().isForbidden());

    // Owner can view and cancel
    mockMvc.perform(get("/api/bookings/" + bookingId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(bookingId));

    mockMvc.perform(patch("/api/bookings/" + bookingId + "/cancel")
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CANCELLED"));

    // Seats are released back to AVAILABLE
    assertThat(showtimeSeatRepository.findById(seat1.getId()).orElseThrow().getStatus())
        .isEqualTo(ShowtimeSeatStatus.AVAILABLE);
    assertThat(showtimeSeatRepository.findById(seat2.getId()).orElseThrow().getStatus())
        .isEqualTo(ShowtimeSeatStatus.AVAILABLE);
  }

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void bookingExpirationReleasesHeldSeats() {
    seat1.setStatus(ShowtimeSeatStatus.HELD);
    showtimeSeatRepository.saveAndFlush(seat1);

    Booking expiredBooking = new Booking(
        customerUserId,
        showtime,
        new BigDecimal("75000.00"),
        OffsetDateTime.now().minusMinutes(1));
    expiredBooking.addItem(new BookingItem(seat1, seat1.getPrice()));
    expiredBooking = bookingRepository.saveAndFlush(expiredBooking);

    entityManager.clear();

    boolean expired = bookingExpiryService.expireOne(expiredBooking.getId());
    assertThat(expired).isTrue();

    Booking reloadedBooking = bookingRepository.findById(expiredBooking.getId()).orElseThrow();
    assertThat(reloadedBooking.getStatus()).isEqualTo(BookingStatus.EXPIRED);

    ShowtimeSeat reloadedSeat = showtimeSeatRepository.findById(seat1.getId()).orElseThrow();
    assertThat(reloadedSeat.getStatus()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
  }
}
