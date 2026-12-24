package koda.movie.demo.auth.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import koda.movie.demo.auth.dtos.UserResponse;
import koda.movie.demo.auth.service.AccountService;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class CurrentAccount {

  private final AccountService accountService;

  public UserResponse requireActiveUser() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof Jwt jwt)) {
      throw new AccessDeniedException("Authentication is required");
    }
    long id = Long.parseLong(jwt.getSubject());
    return accountService.findActive(id)
        .orElseThrow(() -> new AccessDeniedException("Account is inactive or not found"));
  }

  public long requireAnyRole(String... allowedRoles) {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    var active = requireActiveUser();
    for (String role : allowedRoles) {
      if (active.roles().contains(role)
          && auth.getAuthorities().stream().anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()))) {
        return active.id();
      }
    }
    throw new AccessDeniedException("Insufficient permissions for this resource");
  }
}
