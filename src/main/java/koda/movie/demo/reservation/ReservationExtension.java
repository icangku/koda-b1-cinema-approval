package koda.movie.demo.reservation;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import koda.movie.demo.booking.Booking;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "reservation_extensions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReservationExtension {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "reservation_id", nullable = false, unique = true, updatable = false)
  private Booking reservation;

  @Column(name = "requested_by", nullable = false, updatable = false)
  private long requestedBy;

  @Column(name = "requested_at", nullable = false, updatable = false)
  private OffsetDateTime requestedAt;

  @Column(name = "request_reason", nullable = false, length = 255, updatable = false)
  private String requestReason;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private ExtensionStatus status;

  @Column(name = "decided_by")
  private Long decidedBy;

  @Column(name = "decided_at")
  private OffsetDateTime decidedAt;

  @Column(name = "rejection_reason", length = 500)
  private String rejectionReason;

  @Column(name = "original_expires_at", nullable = false, updatable = false)
  private OffsetDateTime originalExpiresAt;

  @Column(name = "approved_expires_at")
  private OffsetDateTime approvedExpiresAt;

  public ReservationExtension(
      Booking reservation,
      long requestedBy,
      String requestReason,
      OffsetDateTime requestedAt,
      OffsetDateTime originalExpiresAt) {
    this.reservation = reservation;
    this.requestedBy = requestedBy;
    this.requestReason = requestReason;
    this.requestedAt = requestedAt;
    this.originalExpiresAt = originalExpiresAt;
    this.status = ExtensionStatus.PENDING;
  }

  public boolean isPending() {
    return status == ExtensionStatus.PENDING;
  }
}
