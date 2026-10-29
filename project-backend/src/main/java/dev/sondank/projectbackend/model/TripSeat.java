package dev.sondank.projectbackend.model;


import dev.sondank.projectbackend.model.enums.SeatType;
import dev.sondank.projectbackend.model.enums.TripSeatStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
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
@Table(name = "trip_seat")
public class TripSeat {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "trip_id", nullable = false)
  private Trip trip;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "seat_template_id")
  private SeatTemplate seatTemplate;

  private String sectionCode;
  private String seatLabel;
  private String seatClass;
  private Integer rowNumber;
  private Integer columnNumber;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private SeatType seatType;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private TripSeatStatus status;

  @OneToMany(mappedBy = "tripSeat", fetch = FetchType.LAZY)
  private java.util.List<Ticket> tickets = new java.util.ArrayList<>();


}
