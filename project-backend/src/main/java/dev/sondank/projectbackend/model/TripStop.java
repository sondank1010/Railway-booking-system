package dev.sondank.projectbackend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "trip_stop")
public class TripStop {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "trip_id", nullable = false)
  private Trip trip;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "station_id", nullable = false)
  private Station station;

  private long stopSequence;

  private java.sql.Timestamp arriveAt;
  private java.sql.Timestamp departureAt;

  @OneToMany(mappedBy = "originStop", fetch = FetchType.LAZY)
  private java.util.List<TripFare> originFares = new java.util.ArrayList<>();

  @OneToMany(mappedBy = "destinationStop", fetch = FetchType.LAZY)
  private java.util.List<TripFare> destinationFares = new java.util.ArrayList<>();

  @OneToMany(mappedBy = "originStop", fetch = FetchType.LAZY)
  private java.util.List<Ticket> originTickets = new java.util.ArrayList<>();

  @OneToMany(mappedBy = "destinationStop", fetch = FetchType.LAZY)
  private java.util.List<Ticket> destinationTickets = new java.util.ArrayList<>();




}
