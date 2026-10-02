package dev.sondank.projectbackend.dto.trip;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.sondank.projectbackend.model.enums.TripStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Request body for partially updating a trip")
public class TripUpdateRequest {
    @Getter
    @Schema(description = "Unique trip code", example = "SE1-20261001")
    @Size(max = 40, message = "Trip code must not exceed 40 characters")
    private String tripCode;
    private boolean tripCodeProvided;

    @Getter
    @Schema(description = "Route identifier")
    private UUID routeId;
    private boolean routeIdProvided;

    @Getter
    @Schema(description = "Vehicle identifier")
    private UUID vehicleId;
    private boolean vehicleIdProvided;

    @Getter
    @Schema(description = "Scheduled departure time")
    private OffsetDateTime departureAt;
    private boolean departureAtProvided;

    @Getter
    @Schema(description = "Scheduled arrival time; send null to clear")
    private OffsetDateTime arrivalAt;
    private boolean arrivalAtProvided;

    @Getter
    @Schema(description = "Trip status")
    private TripStatus status;
    private boolean statusProvided;

    @Getter
    @Schema(description = "Time when booking opens; send null to clear")
    private Instant bookingOpenAt;
    private boolean bookingOpenAtProvided;

    @Getter
    @Schema(description = "Time when booking closes; send null to clear")
    private Instant bookingCloseAt;
    private boolean bookingCloseAtProvided;

    @JsonSetter
    public void setTripCode(String tripCode) {
        this.tripCodeProvided = true;
        this.tripCode = tripCode == null ? null : tripCode.trim().toUpperCase();
    }

    @JsonSetter
    public void setRouteId(UUID routeId) {
        this.routeIdProvided = true;
        this.routeId = routeId;
    }

    @JsonSetter
    public void setVehicleId(UUID vehicleId) {
        this.vehicleIdProvided = true;
        this.vehicleId = vehicleId;
    }

    @JsonSetter
    public void setDepartureAt(OffsetDateTime departureAt) {
        this.departureAtProvided = true;
        this.departureAt = departureAt;
    }

    @JsonSetter
    public void setArrivalAt(OffsetDateTime arrivalAt) {
        this.arrivalAtProvided = true;
        this.arrivalAt = arrivalAt;
    }

    @JsonSetter
    public void setStatus(TripStatus status) {
        this.statusProvided = true;
        this.status = status;
    }

    @JsonSetter
    public void setBookingOpenAt(Instant bookingOpenAt) {
        this.bookingOpenAtProvided = true;
        this.bookingOpenAt = bookingOpenAt;
    }

    @JsonSetter
    public void setBookingCloseAt(Instant bookingCloseAt) {
        this.bookingCloseAtProvided = true;
        this.bookingCloseAt = bookingCloseAt;
    }

    @JsonIgnore
    public boolean isTripCodeProvided() { return tripCodeProvided; }

    @JsonIgnore
    public boolean isRouteIdProvided() { return routeIdProvided; }

    @JsonIgnore
    public boolean isVehicleIdProvided() { return vehicleIdProvided; }

    @JsonIgnore
    public boolean isDepartureAtProvided() { return departureAtProvided; }

    @JsonIgnore
    public boolean isArrivalAtProvided() { return arrivalAtProvided; }

    @JsonIgnore
    public boolean isStatusProvided() { return statusProvided; }

    @JsonIgnore
    public boolean isBookingOpenAtProvided() { return bookingOpenAtProvided; }

    @JsonIgnore
    public boolean isBookingCloseAtProvided() { return bookingCloseAtProvided; }

    @JsonIgnore
    public boolean hasAnyField() {
        return tripCodeProvided || routeIdProvided || vehicleIdProvided || departureAtProvided
                || arrivalAtProvided || statusProvided || bookingOpenAtProvided || bookingCloseAtProvided;
    }
}
