package koda.movie.demo.auth.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import koda.movie.demo.auth.models.Role;

public interface RoleRepository extends JpaRepository<Role, String> {
}
