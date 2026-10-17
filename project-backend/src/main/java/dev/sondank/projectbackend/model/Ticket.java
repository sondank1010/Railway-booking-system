package dev.sondank.projectbackend.model;

import dev.sondank.projectbackend.model.enums.TicketStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "ticket")
public class Ticket {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "booking_id", nullable = false)
  private Booking booking;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "passenger_id", nullable = false)
  private BookingPassenger passenger;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "trip_id", nullable = false)
  private Trip trip;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "trip_seat_id", nullable = false)
  private TripSeat tripSeat;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "origin_stop_id", nullable = false)
  private TripStop originStop;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "destination_stop_id", nullable = false)
  private TripStop destinationStop;

  @Column(
          name = "ticket_code",
          nullable = false,
          unique = true,
          updatable = false,
          length = 30
  )
  private String ticketCode;

  private int originSequence;
  private int destinationSequence;
  private String seatLabel;

  @Column(name = "price_amount",  precision = 12, scale = 2)
  private BigDecimal priceAmount;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private TicketStatus status;

  private Instant heldUntil;
  private Instant createdAt;
  private Instant updatedAt;



}
