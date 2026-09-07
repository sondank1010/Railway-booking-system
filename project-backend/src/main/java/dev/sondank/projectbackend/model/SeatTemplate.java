package dev.sondank.projectbackend.model;

import dev.sondank.projectbackend.model.enums.SeatType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "seat_template")
public class SeatTemplate {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "section_id", nullable = false)
  private VehicleSection section;

  private String seatLabel;

  private String seatClass;

  @Enumerated(EnumType.STRING)
  private SeatType seatType;
  private long rowNumber;
  private long columnNumber;
  private boolean isActive;



}
