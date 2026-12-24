package koda.movie.demo.auth.service;

import java.util.Locale;
import java.util.Optional;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import koda.movie.demo.auth.dtos.UserResponse;
import koda.movie.demo.auth.models.AppUser;
import koda.movie.demo.auth.repositories.AppUserRepository;
import koda.movie.demo.auth.repositories.RoleRepository;
import koda.movie.demo.auth.security.CinemaPrincipal;
import koda.movie.demo.exception.DuplicateResourceException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AccountService implements UserDetailsService {

  private final AppUserRepository users;
  private final RoleRepository roles;

  private String normalize(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }

  @Transactional
  public UserResponse createCustomer(String email, String passwordHash) {
    String normalizedEmail = normalize(email);
    if (users.existsByEmail(normalizedEmail)) {
      throw new DuplicateResourceException("Email is already registered: " + normalizedEmail);
    }
    var customerRole = roles.findById("CUSTOMER")
        .orElseThrow(() -> new IllegalStateException("CUSTOMER role is not available"));
    var account = new AppUser(normalizedEmail, passwordHash, customerRole);
    var saved = users.saveAndFlush(account);
    return UserResponse.from(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public UserDetails loadUserByUsername(String email) {
    var account = users.findByEmail(normalize(email))
        .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    return new CinemaPrincipal(account);
  }

  @Transactional(readOnly = true)
  public Optional<UserResponse> findActive(long id) {
    return users.findByIdAndEnabledTrue(id)
        .map(UserResponse::from);
  }
}
