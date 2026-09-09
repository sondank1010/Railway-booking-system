package dev.sondank.projectbackend.model;


import dev.sondank.projectbackend.model.enums.TransportType;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@AllArgsConstructor
@Table(name = "route")
public class Route {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;
  private String code;
  private String name;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private TransportType transportType;

  private String description;
  private boolean isActive;
  private Instant createdAt;
  private Instant updatedAt;

  @OneToMany(mappedBy = "route", fetch = FetchType.LAZY)
  private List<RouteStop> stops = new ArrayList<>();

  @OneToMany(mappedBy = "route", fetch = FetchType.LAZY)
  private List<Trip> trips = new ArrayList<>();

}
