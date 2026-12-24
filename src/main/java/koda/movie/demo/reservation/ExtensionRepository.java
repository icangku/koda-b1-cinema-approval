package koda.movie.demo.reservation;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExtensionRepository extends JpaRepository<ReservationExtension, Long> {
  Optional<ReservationExtension> findByReservationId(long reservationId);
}
