package koda.movie.demo.studio;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import koda.movie.demo.cinema.Cinema;
import koda.movie.demo.seat.Seat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "studios", uniqueConstraints = {
    @UniqueConstraint(name = "uq_studios_cinema_name", columnNames = { "cinema_id", "name" })
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Studio {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "cinema_id", nullable = false)
  private Cinema cinema;

  @Column(nullable = false, length = 80)
  private String name;

  @Column(name = "studio_type", nullable = false, length = 40)
  private String studioType;

  @Column(nullable = false)
  private Integer capacity;

  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  @Builder.Default
  @OneToMany(mappedBy = "studio", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)

  private List<Seat> seats = new ArrayList<>();

  public void addSeat(Seat seat) {
    seats.add(seat);
    seat.setStudio(this);
  }

  public void removeSeat(Seat seat) {
    seats.remove(seat);
    seat.setStudio(null);
  }

  @PrePersist
  protected void onCreate() {
    OffsetDateTime now = OffsetDateTime.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PostPersist
  protected void onUpdate() {
    this.updatedAt = OffsetDateTime.now();
  }
}
