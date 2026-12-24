package koda.movie.demo.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Validated
@ConfigurationProperties(prefix = "cinema.jwt")
public record JwtProperties(
    @NotBlank String issuer,
    @NotBlank String audience,
    @Min(1) @Max(60) int ttlMinutes,
    @NotBlank String secretBase64) {

  @Override
  public String toString() {
    return "JwtProperties[hidden]";
  }
}
