package dev.sondank.projectbackend.model;


import dev.sondank.projectbackend.model.enums.PassengerType;
import jakarta.persistence.*;
import lombok.*;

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
  private PassengerType passengerType;

  private String phone;
  private String email;
  private java.sql.Timestamp createdAt;

  @OneToMany(mappedBy = "passenger", fetch = FetchType.LAZY)
  private List<Ticket> tickets = new ArrayList<>();


}
