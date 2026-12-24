package koda.movie.demo.booking;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingNotificationRepository extends JpaRepository<BookingNotification, Long> {

  Optional<BookingNotification> findByBookingIdAndEventType(Long bookingId, String eventType);

  List<BookingNotification> findByStatus(BookingNotificationStatus status);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("""
      update BookingNotification n
         set n.status = koda.movie.demo.booking.BookingNotificationStatus.SENDING,
             n.attemptCount = n.attemptCount + 1,
             n.updatedAt = :now
       where n.id = :id
         and n.status = koda.movie.demo.booking.BookingNotificationStatus.PENDING
      """)
  int claimForSending(@Param("id") Long id, @Param("now") OffsetDateTime now);
}
