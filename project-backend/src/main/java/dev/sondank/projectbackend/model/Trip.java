package dev.sondank.projectbackend.model;

import dev.sondank.projectbackend.model.enums.TripStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "trip")
public class Trip {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;
  private String tripCode;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "route_id", nullable = false)
  private Route route;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "vehicle_id", nullable = false)
  private Vehicle vehicle;

  private OffsetDateTime departureAt;
  private OffsetDateTime arrivalAt;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private TripStatus status;

  private Instant bookingOpenAt;
  private Instant bookingCloseAt;
  private Instant createdAt;
  private Instant updatedAt;

  @OneToMany(mappedBy = "trip", fetch = FetchType.LAZY)
  private java.util.List<TripStop> stops = new java.util.ArrayList<>();

  @OneToMany(mappedBy = "trip", fetch = FetchType.LAZY)
  private java.util.List<TripSeat> seats = new java.util.ArrayList<>();

  @OneToMany(mappedBy = "trip", fetch = FetchType.LAZY)
  private java.util.List<TripFare> fares = new java.util.ArrayList<>();

  @OneToMany(mappedBy = "trip", fetch = FetchType.LAZY)
  private java.util.List<Ticket> tickets = new java.util.ArrayList<>();



}
