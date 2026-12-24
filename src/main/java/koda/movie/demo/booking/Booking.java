package koda.movie.demo.booking;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import koda.movie.demo.showtime.Showtime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "showtime_id", nullable = false)
  private Showtime showtime;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private BookingStatus status = BookingStatus.PENDING_PAYMENT;

  @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
  private BigDecimal totalAmount;

  @Column(name = "expires_at", nullable = false)
  private OffsetDateTime expiresAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  @OneToMany(mappedBy = "booking", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
  private List<BookingItem> items = new ArrayList<>();

  public Booking(Long userId, Showtime showtime, BigDecimal totalAmount, OffsetDateTime expiresAt) {
    this.userId = userId;
    this.showtime = showtime;
    this.status = BookingStatus.PENDING_PAYMENT;
    this.totalAmount = totalAmount;
    this.expiresAt = expiresAt;
  }

  public void addItem(BookingItem item) {
    items.add(item);
    item.setBooking(this);
  }

  public boolean isActiveAt(OffsetDateTime now) {
    return this.status == BookingStatus.PENDING_PAYMENT && this.expiresAt.isAfter(now);
  }

  public boolean expireIfDue(OffsetDateTime now) {
    if (this.status == BookingStatus.PENDING_PAYMENT && !this.expiresAt.isAfter(now)) {
      this.status = BookingStatus.EXPIRED;
      return true;
    }
    return false;
  }

  @PrePersist
  protected void onCreate() {
    OffsetDateTime now = OffsetDateTime.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PreUpdate
  protected void onUpdate() {
    this.updatedAt = OffsetDateTime.now();
  }
}
