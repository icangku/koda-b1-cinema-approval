package koda.movie.demo.auth.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import koda.movie.demo.auth.models.AppUser;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

  @EntityGraph(attributePaths = "roles")
  Optional<AppUser> findByEmail(String email);

  @EntityGraph(attributePaths = "roles")
  Optional<AppUser> findByIdAndEnabledTrue(Long id);

  boolean existsByEmail(String email);
}
