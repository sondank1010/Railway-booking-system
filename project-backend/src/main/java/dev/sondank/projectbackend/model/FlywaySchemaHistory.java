package dev.sondank.projectbackend.model;



import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "flyway_schema_history")
public class FlywaySchemaHistory {

  private long installedRank;
  private String version;
  private String description;
  private String type;
  private String script;
  private long checksum;
  private String installedBy;
  private java.sql.Timestamp installedOn;
  private long executionTime;
  private boolean success;


}
