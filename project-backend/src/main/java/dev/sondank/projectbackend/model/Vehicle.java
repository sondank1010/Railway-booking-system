package dev.sondank.projectbackend.model;


import dev.sondank.projectbackend.model.enums.VehicleStatus;
import dev.sondank.projectbackend.model.enums.VehicleType;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "vehicle")
public class Vehicle {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private String code;
  private String name;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private VehicleType vehicleType;

  private String operator;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private VehicleStatus status;

  private Instant createdAt;
  private Instant updatedAt;

  @OneToMany(mappedBy = "vehicle", fetch = FetchType.LAZY)
  private List<VehicleSection> sections = new ArrayList<>();

  @OneToMany(mappedBy = "vehicle", fetch = FetchType.LAZY)
  private List<Trip> trips = new ArrayList<>();



}
