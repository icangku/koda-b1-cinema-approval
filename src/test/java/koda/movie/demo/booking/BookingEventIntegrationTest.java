package koda.movie.demo.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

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
class BookingEventIntegrationTest {

  @Autowired
  private WebApplicationContext context;

  @Autowired
  private AppUserRepository appUserRepository;

  @Autowired
  private RoleRepository roleRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private JwtDecoder jwtDecoder;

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
  private BookingService bookingService;

  @Autowired
  private TransactionTemplate transactionTemplate;

  @MockitoSpyBean
  private BookingNotificationService bookingNotificationService;

  private MockMvc mockMvc;

  private String customerToken;
  private Long customerUserId;
  private Showtime showtime;
  private ShowtimeSeat seat1;
  private ShowtimeSeat seat2;

  @BeforeEach
  void setUp() throws Exception {
    reset(bookingNotificationService);

    mockMvc = MockMvcBuilders.webAppContextSetup(context)
        .apply(springSecurity())
        .build();

    customerToken = createCustomerAndLogin();

    Cinema cinema = cinemaRepository.save(Cinema.builder()
        .name("Event Cinema " + UUID.randomUUID())
        .city("Jakarta")
        .address("Jl. Event No. 1")
        .build());

    Studio studio = studioRepository.save(Studio.builder()
        .cinema(cinema)
        .name("Studio Event")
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

    Seat rawSeat2 = seatRepository.save(Seat.builder()
        .studio(studio)
        .seatNumber("E2")
        .rowLabel("E")
        .seatType("REGULAR")
        .isAvailable(true)
        .build());

    Movie movie = movieRepository.save(Movie.builder()
        .title("Event Movie " + UUID.randomUUID())
        .synopsis("Synopsis")
        .genre("DRAMA")
        .durationMinutes(115)
        .rating("PG")
        .releaseDate(java.time.LocalDate.of(2025, 2, 1))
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

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  private String createCustomerAndLogin() throws Exception {
    String email = "event-customer-" + UUID.randomUUID() + "@kodacinema.com";
    String password = "Password123!";
    var role = roleRepository.findById("CUSTOMER").orElseThrow();
    var user = appUserRepository.saveAndFlush(new AppUser(email, passwordEncoder.encode(password), role));
    customerUserId = user.getId();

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
  void successfulBookingCommitsAndTriggersBookingHeldNotification() throws Exception {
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

    ArgumentCaptor<BookingHeld> eventCaptor = ArgumentCaptor.forClass(BookingHeld.class);
    verify(bookingNotificationService, times(1)).sendBookingHeld(eventCaptor.capture());

    BookingHeld captured = eventCaptor.getValue();
    assertThat(captured.bookingId()).isEqualTo(bookingId);
    assertThat(captured.userId()).isEqualTo(customerUserId);
    assertThat(captured.showtimeId()).isEqualTo(showtime.getId());
    assertThat(captured.showtimeSeatIds()).containsExactly(seat1.getId());
    assertThat(captured.totalAmount()).isEqualByComparingTo("75000.00");
    assertThat(captured.expiresAt()).isNotNull();

    assertThat(showtimeSeatRepository.findById(seat1.getId()).orElseThrow().getStatus())
        .isEqualTo(ShowtimeSeatStatus.HELD);
  }

  @Test
  void rolledBackBookingDoesNotTriggerBookingHeldNotification() {
    Jwt jwt = jwtDecoder.decode(customerToken);
    SecurityContextHolder.getContext().setAuthentication(
        new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));

    CreateBookingRequest request = new CreateBookingRequest(showtime.getId(), List.of(seat2.getId()));

    assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
      bookingService.createBooking(request);
      throw new IllegalStateException("Simulated rollback after publishing BookingHeld");
    }))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Simulated rollback after publishing BookingHeld");

    verifyNoInteractions(bookingNotificationService);
    assertThat(bookingRepository.findByUserIdOrderByCreatedAtDesc(customerUserId)).isEmpty();
    assertThat(showtimeSeatRepository.findById(seat2.getId()).orElseThrow().getStatus())
        .isEqualTo(ShowtimeSeatStatus.AVAILABLE);
  }
}
