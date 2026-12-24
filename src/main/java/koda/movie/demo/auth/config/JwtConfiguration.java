package koda.movie.demo.auth.config;

import java.time.Duration;
import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtAudienceValidator;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration(proxyBeanMethods = false)
public class JwtConfiguration {

  @Bean
  SecretKey jwtKey(JwtProperties properties) {
    byte[] bytes = Base64.getDecoder().decode(properties.secretBase64());
    if (bytes.length < 32) {
      throw new IllegalStateException("JWT secret key must be at least 32 bytes");
    }
    return new SecretKeySpec(bytes, "HmacSHA256");
  }

  @Bean
  JwtEncoder jwtEncoder(SecretKey key) {
    return NimbusJwtEncoder.withSecretKey(key)
        .algorithm(MacAlgorithm.HS256)
        .build();
  }

  private static boolean validSubject(String subject) {
    try {
      return Long.parseLong(subject) > 0;
    } catch (NumberFormatException e) {
      return false;
    }
  }

  @Bean
  JwtDecoder jwtDecoder(SecretKey key, JwtProperties properties) {
    var decoder = NimbusJwtDecoder.withSecretKey(key)
        .macAlgorithm(MacAlgorithm.HS256)
        .build();
    var timeValidator = new JwtTimestampValidator(Duration.ofSeconds(5));
    timeValidator.setAllowEmptyExpiryClaim(false);
    var subjectValidator = new JwtClaimValidator<String>("sub", JwtConfiguration::validSubject);
    decoder.setJwtValidator(
        JwtValidators.createDefaultWithValidators(
            timeValidator,
            new JwtIssuerValidator(properties.issuer()),
            new JwtAudienceValidator(properties.audience()),
            subjectValidator));
    return decoder;
  }
}
