package dev.sondank.projectbackend.model;


import dev.sondank.projectbackend.model.enums.VehicleStatus;
import dev.sondank.projectbackend.model.enums.VehicleType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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
  private VehicleType vehicleType;

  private String operator;

  @Enumerated(EnumType.STRING)
  private VehicleStatus status;

  private java.sql.Timestamp createdAt;
  private java.sql.Timestamp updatedAt;

  @OneToMany(mappedBy = "vehicle", fetch = FetchType.LAZY)
  private List<VehicleSection> sections = new ArrayList<>();

  @OneToMany(mappedBy = "vehicle", fetch = FetchType.LAZY)
  private List<Trip> trips = new ArrayList<>();



}
