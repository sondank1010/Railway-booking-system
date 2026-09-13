package dev.sondank.projectbackend.model;

import dev.sondank.projectbackend.model.enums.VehicleSectionType;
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
@Table(name="vehicle_section", uniqueConstraints = {@UniqueConstraint(
        name = "uk_vehicle_section_vehicle_display_order",
        columnNames = {"vehicle_id", "display_order"}
)})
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
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private VehicleSectionType sectionType;

  private Integer displayOrder;

  @OneToMany(mappedBy = "section", fetch = FetchType.LAZY)
  private java.util.List<SeatTemplate> seatTemplates = new java.util.ArrayList<>();



}
