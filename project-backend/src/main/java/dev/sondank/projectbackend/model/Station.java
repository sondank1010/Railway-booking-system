package dev.sondank.projectbackend.model;

import dev.sondank.projectbackend.model.enums.StationType;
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
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "station")
public class Station {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private String code;
  private String name;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private StationType stationType;

  private String address;
  private String city;
  private boolean isActive;
  private Instant createdAt;
  private Instant updatedAt;

  @OneToMany(mappedBy = "station", fetch = FetchType.LAZY)
  private List<RouteStop> routeStops = new ArrayList<>();

  @OneToMany(mappedBy = "station", fetch = FetchType.LAZY)
  private List<TripStop> tripStops = new ArrayList<>();


}
