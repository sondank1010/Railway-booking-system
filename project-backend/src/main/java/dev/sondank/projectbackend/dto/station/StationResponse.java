package dev.sondank.projectbackend.dto.station;

import com.fasterxml.jackson.annotation.JsonInclude;
import dev.sondank.projectbackend.model.Station;
import dev.sondank.projectbackend.model.enums.StationType;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO for {@link Station}
 */
public record StationResponse(
         UUID id,
         String code,
         String name,
         StationType stationType,
         String address,
         String city,
         Boolean isActive,
         Instant createdAt,
         Instant updatedAt
         )  {
}