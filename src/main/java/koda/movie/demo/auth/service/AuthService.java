package koda.movie.demo.auth.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import koda.movie.demo.auth.dtos.LoginRequest;
import koda.movie.demo.auth.dtos.RegisterRequest;
import koda.movie.demo.auth.dtos.TokenResponse;
import koda.movie.demo.auth.dtos.UserResponse;
import koda.movie.demo.auth.security.CinemaPrincipal;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

  private final PasswordEncoder passwordEncoder;
  private final AccountService accountService;
  private final AuthenticationManager authenticationManager;
  private final TokenService tokenService;

  public UserResponse register(RegisterRequest request) {
    var hash = passwordEncoder.encode(request.password());
    return accountService.createCustomer(request.email(), hash);
  }

  public TokenResponse login(LoginRequest request) {
    var attempt = UsernamePasswordAuthenticationToken.unauthenticated(
        request.email(),
        request.password());
    var result = authenticationManager.authenticate(attempt);
    var principal = (CinemaPrincipal) result.getPrincipal();
    return tokenService.issue(principal);
  }
}
