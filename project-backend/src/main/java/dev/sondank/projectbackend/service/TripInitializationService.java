package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.trip.*;
import dev.sondank.projectbackend.model.*;
import dev.sondank.projectbackend.model.enums.TripSeatStatus;
import dev.sondank.projectbackend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TripInitializationService {

    private final RouteStopRepository routeStopRepository;
    private final StationRepository stationRepository;
    private final SeatTemplateRepository seatTemplateRepository;
    private final TripStopRepository tripStopRepository;
    private final TripSeatRepository tripSeatRepository;
    private final TripFareRepository tripFareRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void initialize(Trip trip, TripCreateRequest request) {
        Map<Integer, TripStop> stops = request.originStationId() != null || request.destinationStationId() != null
                ? buildDirectStops(trip, request) : buildStops(trip, request);

        List<SeatTemplate> templates =
                seatTemplateRepository.findActiveSeatsByVehicleId(
                        trip.getVehicle().getId()
                );

        List<TripSeat> seats = buildSeats(trip, templates);
        List<TripFare> fares =
                buildFares(trip, stops, templates, request.fares());

        tripStopRepository.saveAll(stops.values());
        tripSeatRepository.saveAll(seats);
        tripFareRepository.saveAll(fares);

        // Đồng bộ collection để object trip cũng phản ánh dữ liệu vừa tạo.
        trip.getStops().addAll(stops.values());
        trip.getSeats().addAll(seats);
        trip.getFares().addAll(fares);
    }

    // Direct journeys keep two internal stops for existing ticket/fare foreign keys.
    // They do not require route_stop configuration or intermediate schedules.
    private Map<Integer, TripStop> buildDirectStops(Trip trip, TripCreateRequest request) {
        if (request.originStationId() == null || request.destinationStationId() == null
                || request.originStationId().equals(request.destinationStationId()) || request.stops() != null) {
            throw badRequest("Provide distinct origin and destination without intermediate stops");
        }
        if (trip.getArrivalAt() == null || trip.getDepartureAt() == null
                || !trip.getArrivalAt().isAfter(trip.getDepartureAt())) {
            throw badRequest("Arrival must be after departure");
        }
        Map<Integer, TripStop> result = new LinkedHashMap<>();
        var ids = List.of(request.originStationId(), request.destinationStationId());
        for (int i = 0; i < ids.size(); i++) {
            Station station = stationRepository.findById(ids.get(i))
                    .orElseThrow(() -> badRequest("Station not found"));
            if (!Boolean.TRUE.equals(station.getIsActive())) throw badRequest("Station must be active");
            if (!station.getStationType().name().equals("MIXED")
                    && !station.getStationType().name().equals(trip.getRoute().getTransportType().name())) {
                throw badRequest("Station type does not match route transport type");
            }
            TripStop stop = new TripStop();
            stop.setTrip(trip);
            stop.setStation(station);
            stop.setStopSequence(i + 1);
            if (i == 0) stop.setDepartureAt(trip.getDepartureAt().toInstant());
            else stop.setArriveAt(trip.getArrivalAt().toInstant());
            result.put(i + 1, stop);
        }
        return result;
    }

    private Map<Integer, TripStop> buildStops(
            Trip trip,
            TripCreateRequest request
    ) {
        List<RouteStop> routeStops =
                routeStopRepository.findAllByRoute_IdOrderByStopSequenceAsc(
                        trip.getRoute().getId()
                );

        if (routeStops.size() < 2) {
            throw conflict("Route must have at least two stops");
        }

        Map<Integer, TripStopCreateRequest> schedules = new HashMap<>();

        for (TripStopCreateRequest schedule : request.stops()) {
            if (schedules.putIfAbsent(
                    schedule.stopSequence(), schedule
            ) != null) {
                throw badRequest("Duplicate stop sequence");
            }
        }

        if (schedules.size() != routeStops.size()) {
            throw badRequest("Schedule must include every route stop");
        }

        Map<Integer, TripStop> result = new LinkedHashMap<>();
        Instant previousDeparture = null;

        for (int i = 0; i < routeStops.size(); i++) {
            RouteStop routeStop = routeStops.get(i);
            TripStopCreateRequest schedule =
                    schedules.get(routeStop.getStopSequence());

            if (schedule == null) {
                throw badRequest(
                        "Missing schedule for stop sequence: "
                                + routeStop.getStopSequence()
                );
            }

            boolean first = i == 0;
            boolean last = i == routeStops.size() - 1;

            Instant arrival = schedule.arriveAt();
            Instant departure = schedule.departureAt();

            // Điểm đầu chỉ cần giờ đi; điểm cuối chỉ cần giờ đến.
            if (first && arrival != null) {
                throw badRequest("First stop must not have an arrival time");
            }

            if (last && departure != null) {
                throw badRequest("Last stop must not have a departure time");
            }

            if (!first && arrival == null) {
                throw badRequest("Arrival time is required after the first stop");
            }

            if (!last && departure == null) {
                throw badRequest("Departure time is required before the last stop");
            }

            if (arrival != null && departure != null
                    && departure.isBefore(arrival)) {
                throw badRequest("Departure must not be before arrival");
            }

            if (previousDeparture != null
                    && !arrival.isAfter(previousDeparture)) {
                throw badRequest(
                        "Arrival must be after departure from the previous stop"
                );
            }

            if (first) {
                assert departure != null;
                if (!departure.equals(trip.getDepartureAt().toInstant())) {
                    throw badRequest(
                            "First stop departure must match trip departure"
                    );
                }
            }

            if (last
                    && !arrival.equals(trip.getArrivalAt().toInstant())) {
                throw badRequest(
                        "Last stop arrival must match trip arrival"
                );
            }

            TripStop stop = new TripStop();
            stop.setTrip(trip);
            stop.setStation(routeStop.getStation());
            stop.setStopSequence(routeStop.getStopSequence());
            stop.setArriveAt(arrival);
            stop.setDepartureAt(departure);

            result.put(stop.getStopSequence(), stop);
            previousDeparture = departure;
        }

        return result;
    }

    private List<TripSeat> buildSeats(
            Trip trip,
            List<SeatTemplate> templates
    ) {
        if (templates.isEmpty()) {
            throw conflict("Vehicle has no active seats");
        }

        Set<String> labels = new HashSet<>();
        List<TripSeat> seats = new ArrayList<>();

        for (SeatTemplate template : templates) {
            String label = template.getSeatLabel();

            if (label == null || label.isBlank()) {
                throw conflict("Seat template has no label");
            }

            if (template.getSeatClass() == null
                    || template.getSeatClass().isBlank()) {
                throw conflict("Seat template has no seat class: " + label);
            }

            // Schema hiện tại unique(trip_id, seat_label).
            if (!labels.add(label)) {
                throw conflict(
                        "Seat labels must be unique across this vehicle: "
                                + label
                );
            }

            TripSeat seat = new TripSeat();
            seat.setTrip(trip);
            seat.setSeatTemplate(template);
            seat.setSectionCode(template.getSection().getCode());
            seat.setSeatLabel(label);
            seat.setSeatClass(template.getSeatClass());
            seat.setRowNumber(template.getRowNumber());
            seat.setColumnNumber(template.getColumnNumber());
            seat.setSeatType(template.getSeatType());
            seat.setStatus(TripSeatStatus.ACTIVE);

            seats.add(seat);
        }

        return seats;
    }

    private List<TripFare> buildFares(
            Trip trip,
            Map<Integer, TripStop> stops,
            List<SeatTemplate> templates,
            List<TripFareCreateRequest> requests
    ) {
        Set<String> seatClasses = new HashSet<>();

        for (SeatTemplate template : templates) {
            seatClasses.add(template.getSeatClass());
        }

        Set<FareKey> keys = new HashSet<>();
        List<TripFare> fares = new ArrayList<>();

        for (TripFareCreateRequest request : requests) {
            TripStop origin = stops.get(request.originSequence());
            TripStop destination = stops.get(request.destinationSequence());

            if (origin == null || destination == null) {
                throw badRequest("Fare references an unknown stop sequence");
            }

            if (origin.getStopSequence() >= destination.getStopSequence()) {
                throw badRequest("Fare origin must be before destination");
            }

            if (!seatClasses.contains(request.seatClass())) {
                throw badRequest(
                        "Seat class does not exist on this trip: "
                                + request.seatClass()
                );
            }

            FareKey key = new FareKey(
                    request.originSequence(),
                    request.destinationSequence(),
                    request.seatClass()
            );

            if (!keys.add(key)) {
                throw badRequest("Duplicate fare for segment and seat class");
            }

            TripFare fare = new TripFare();
            fare.setTrip(trip);
            fare.setOriginStop(origin);
            fare.setDestinationStop(destination);
            fare.setSeatClass(request.seatClass());
            fare.setAmount(request.amount());

            fares.add(fare);
        }

        return fares;
    }

    private record FareKey(
            int originSequence,
            int destinationSequence,
            String seatClass
    ) {}

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}