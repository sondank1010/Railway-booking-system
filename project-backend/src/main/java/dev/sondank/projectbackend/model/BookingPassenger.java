package dev.sondank.projectbackend.model;


import dev.sondank.projectbackend.model.enums.PassengerType;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.*;

import java.time.Instant;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@Table(name = "booking_passenger")
@AllArgsConstructor
@NoArgsConstructor
public class BookingPassenger {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "booking_id", nullable = false)
  private Booking booking;

  private String firstName;
  private String lastName;
  private String identityNumber;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private PassengerType passengerType;

  private String phone;
  private String email;
  private Instant createdAt;

  @OneToMany(mappedBy = "passenger", fetch = FetchType.LAZY)
  private List<Ticket> tickets = new ArrayList<>();


}
