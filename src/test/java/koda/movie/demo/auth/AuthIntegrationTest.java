package koda.movie.demo.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import koda.movie.demo.auth.repositories.AppUserRepository;

@SpringBootTest
@Transactional
class AuthIntegrationTest {

  @Autowired
  private WebApplicationContext context;

  @Autowired
  private AppUserRepository appUserRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context)
        .apply(springSecurity())
        .build();
  }

  @Test
  void registerLoginAndGetCurrentUserFlowWorks() throws Exception {
    String email = "test-" + UUID.randomUUID() + "@kodacinema.com";
    String rawPassword = "StrongPassword123!";
    String registerPayload = """
        {
          "email": "%s",
          "password": "%s"
        }
        """.formatted(email, rawPassword);

    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerPayload))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNumber())
        .andExpect(jsonPath("$.email").value(email))
        .andExpect(jsonPath("$.roles[0]").value("CUSTOMER"));

    var savedUser = appUserRepository.findByEmail(email).orElseThrow();
    assertThat(savedUser.getPasswordHash()).isNotEqualTo(rawPassword);
    assertThat(passwordEncoder.matches(rawPassword, savedUser.getPasswordHash())).isTrue();

    String loginResult = mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerPayload))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").isNotEmpty())
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.expiresIn").isNumber())
        .andReturn()
        .getResponse()
        .getContentAsString();

    String accessToken = JsonPath.read(loginResult, "$.accessToken");

    mockMvc.perform(get("/api/auth/me")
            .header("Authorization", "Bearer " + accessToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(savedUser.getId()))
        .andExpect(jsonPath("$.email").value(email))
        .andExpect(jsonPath("$.roles[0]").value("CUSTOMER"));
  }

  @Test
  void meWithoutTokenReturnsUnauthorized() throws Exception {
    mockMvc.perform(get("/api/auth/me"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void loginWithWrongPasswordReturnsUnauthorized() throws Exception {
    String email = "wrongpass-" + UUID.randomUUID() + "@kodacinema.com";
    String registerPayload = """
        {
          "email": "%s",
          "password": "StrongPassword123!"
        }
        """.formatted(email);

    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerPayload))
        .andExpect(status().isCreated());

    String badLoginPayload = """
        {
          "email": "%s",
          "password": "WrongPassword123!"
        }
        """.formatted(email);

    mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(badLoginPayload))
        .andExpect(status().isUnauthorized());
  }
}
