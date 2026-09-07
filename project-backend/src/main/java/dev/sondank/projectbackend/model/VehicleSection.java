package dev.sondank.projectbackend.model;

import dev.sondank.projectbackend.model.enums.VehicleSectionType;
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
@Table(name="vehicle_section")
public class VehicleSection {

  @Id
  @GeneratedValue(strategy= GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "vehicle_id", nullable = false)
  private Vehicle vehicle;

  private String code;
  private String name;

  @Enumerated(EnumType.STRING)
  private VehicleSectionType sectionType;
  private long displayOrder;

  @OneToMany(mappedBy = "section", fetch = FetchType.LAZY)
  private java.util.List<SeatTemplate> seatTemplates = new java.util.ArrayList<>();



}
