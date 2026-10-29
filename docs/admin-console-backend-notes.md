# Trip-seat tab completion

- Implemented admin-only `GET /api/v1/trips/{tripId}/seats`. Returns real trip seats, snapshot layout/class, operational status, ticket occupancy, persisted stops and fares. No passenger details are exposed.
- The tab groups seats by section, shows class prices for the full journey, totals, and seat detail on click. VIP is red; ticket status is a separate badge. Manual refresh rereads the backend.
- Legacy multi-stop trips display an explicit warning: occupancy means at least one segment is occupied. Missing whole-journey fares display as unconfigured, never zero.
- `V4__snapshot_trip_seat_layout.sql` adds class/row/column snapshots and backfills existing trips from their current templates once. New trips snapshot at initialization. Historical layouts before this backfill cannot be reconstructed if templates were previously edited.
- Restart backend to apply the Flyway migration and load the endpoint. No existing trips are regenerated or deleted.
- This tab is read-only. It does not edit prices, cancel tickets, block seats or alter templates; those require separate transactional business workflows.

---

# Current update: visual seats and direct journeys

This section supersedes the earlier multi-stop frontend plan below.

- Vehicle sections now use a visual seat grid: click/drag SEAT or BED, drag existing seats to empty cells, drag class tags onto seats, choose an aisle, fill empty cells, generate labels from section/row/column. Each action persists through existing POST/PATCH/DELETE endpoints. Fill is sequential, reports progress, and retains successfully saved seats if a later request fails; it is not atomic bulk saving.
- SeatType has exactly SEAT/BED. Seat class is a string in the backend, not an enum: frontend derives class tags from existing seats and permits custom class codes. Changing a class already used by trips still returns the backend conflict.
- Clicking create-trip from a vehicle pins that vehicle and hides the vehicle dropdown.
- Trip creation is one form with origin/destination, departure/arrival and a full-journey price per class. No intermediate-stop editor or segment-fare matrix.
- Backend TripCreateRequest now accepts `originStationId` and `destinationStationId`, with no `stops` array. Initialization creates exactly two internal TripStop rows (sequences 1/2) to preserve existing ticket/fare foreign keys. No database migration is needed. The legacy stops payload is still accepted for older clients; do not send both formats together.
- Frontend fares use originSequence=1, destinationSequence=2. Restart Spring Boot after these Java changes before testing the new form.
- Existing routes with zero configured stops work: select their origin and destination directly when creating the trip. Routes with stops prefill only the first/last endpoint. The route editor now exposes only origin/destination.
- Remaining backend work: actual trip-seat reads/operational status changes, persisted trip detail reads, and an atomic bulk-layout endpoint if desired. Backend still remains the authority for booking correctness.

---

## Earlier implementation notes (historical; direct-journey update above takes precedence)

# Admin console — frontend integration and backend follow-up

Updated: 2026-10-29. Frontend implemented against controller/service/DTO source in this repository; no backend business logic changed in this task. Revenue and user administration are outside this phase.

## Understand the seat lifecycle

```text
POST /vehicles
  → vehicle metadata only; no sections or seats are created
POST /vehicles/{vehicleId}/sections
  → a coach, floor, or cabin under that vehicle
POST /vehicle-sections/{sectionId}/seats
  → one SeatTemplate in the section
POST /trips
  → Trip + TripStop + TripSeat + TripFare in one backend transaction
```

All Spring endpoints below use `/api/v1`. Frontend browser requests use the allowlisted `/api/admin/...` proxy, with HttpOnly-cookie authentication and an ADMIN role check. Tokens are not exposed to browser JavaScript.

`SeatTemplate` currently means an individual reusable seat definition belonging to a vehicle section. There is no independent layout-template catalog or “apply template to another vehicle” API.

`TripInitializationService` loads only active templates for the chosen vehicle, creates a `TripSeat` for each, copies section code, label and seat type, sets status to ACTIVE and retains the template reference. ACTIVE/BLOCKED describes operational seat status; it does not mean available/sold for every travel segment. Booking occupancy must be interpreted for a particular origin/destination.

The frontend does not create trip seats separately. Its seat count on the create-trip review is a preview from currently active templates, not confirmation of the final persisted trip-seat count. Concurrent template changes are ultimately handled by the backend transaction; add a persisted count/read endpoint if an exact post-create result is needed.

## Frontend delivered

| Route | Behavior |
| --- | --- |
| `/admin` | Workflow overview: vehicle → section/seat template → trip |
| `/admin/vehicles` | Search, type/status filters, sort, server pagination |
| `/admin/vehicles/new` | Create metadata, then redirect to section configuration |
| `/admin/vehicles/[id]` | Edit metadata/status; confirmed deletion; section CRUD; individual seat-template CRUD and activation; paginated seat map/table |
| `/admin/stations` | Paginated search and CRUD for stations |
| `/admin/routes` | Local filtering of the existing non-paginated route list |
| `/admin/routes/new` | Create route and ordered stops |
| `/admin/routes/[id]` | Edit route metadata; separately save/reorder stops; confirmed deletion |
| `/admin/trips` | Trip-code/status/date filtering, sort, server pagination |
| `/admin/trips/new` | Four-step creation: source selection, schedules, segment/class fares, review |
| `/admin/trips/[id]` | Edit allowed trip fields and next lifecycle state; honest unavailable state for trip-seat management |

Theme tokens and all admin CSS are scoped to `.admin-shell`. Admin uses neutral charcoal surfaces and blue actions; public booking pages keep their current theme. Header navigation, responsive mobile menu, loading/empty/error states and form feedback are shared.

## P0 — APIs needed to finish trip detail

### 1. Read the actual seats of a trip

Suggested `GET /trips/{tripId}/seats`, paginated, with optional `sectionCode`, `status`, `seatClass`, `seatLabel` filters. Return `TripSeatResponse`, not vehicle template data:

```json
{
  "id": "trip-seat-uuid",
  "tripId": "trip-uuid",
  "seatTemplateId": "template-uuid",
  "sectionCode": "C01",
  "seatLabel": "C01-01",
  "seatClass": "STANDARD",
  "seatType": "SEAT",
  "rowNumber": 1,
  "columnNumber": 1,
  "status": "ACTIVE"
}
```

Decide whether row/column/class are trip snapshots or live template references. Current `TripSeat` snapshots only some fields; template label/type/position edits must not silently corrupt the trip view. Snapshotting layout at initialization is a possible solution. Keep section identity/order available for grouping.

Frontend integration point: replace the unavailable state in `app/admin/trips/[id]/page.tsx`, reuse `SeatMap` through an explicit TripSeat → display adapter, and add the implemented path/method to the API proxy allowlist. Do not fall back to vehicle templates when this API fails.

### 2. Read persisted stops and fares

- `GET /trips/{tripId}/stops`: station identifier/name/code, sequence, actual scheduled arrive/depart times.
- `GET /trips/{tripId}/fares`: origin/destination stop sequence or IDs, seat class, amount, currency.
- Alternatively return them in a separate aggregate `TripDetailResponse` with a documented size bound.
- Include authoritative `seatCount` / active/blocked counts in the detail or creation response if desired.

Current `TripResponse` returns metadata only. Never reconstruct historical trip stops from a route that may have been edited since trip creation. The frontend currently displays persisted trip departure/arrival and links to its route/vehicle; it does not pretend to know intermediate persisted schedules or fares after reload.

### 3. Mutate operational trip-seat status, if required

Suggested `PATCH /trips/{tripId}/seats/{tripSeatId}` with `{ "status": "BLOCKED" }` or ACTIVE. Define which trip lifecycle states allow changes and what happens if the seat has live holds/confirmed tickets on any segment. Enforce in a transaction and return a meaningful 409 for conflicts. Do not expose unrestricted deletion or a generic CRUD edit for booked seats.

If showing booking occupancy, add a separate query scoped to origin/destination. A train seat can be booked on one segment and available on another; a global “sold” badge would be misleading.

## P1 — contract issues and efficient setup

1. **Add `stationId` to `RouteStopResponse` or an `id` field to `StationRouteResponse`.** Current nested station contains code/name/type/address/city/active but no UUID. For route editing, frontend temporarily resolves station code against all paginated stations. UUID in the response eliminates this extra lookup and the risk of renaming codes during editing.
2. **Unify seat-label uniqueness.** Template create/update checks labels per section, while trip initialization requires labels unique across all active seats of the entire vehicle (`unique(trip_id, seat_label)`). Frontend recommends `C01-01`, `C02-01` and checks duplicates before proceeding. Backend should consistently enforce vehicle-wide labels or adopt a composite section/label identity throughout. Frontend checks cannot prevent concurrent collisions.
3. **Bulk template setup / clone layout.** Currently only one-seat POST exists. A bulk endpoint would make a 40–100 seat setup practical: validate all labels/coordinates, use one atomic transaction, and return structured row errors. Define separate behavior for cloning a vehicle configuration if needed. Frontend intentionally does not silently loop dozens of independent requests and claim atomic saving.
4. **Vehicle scheduling correctness.** Confirm and enforce transport compatibility, active vehicle/route rules, station compatibility, and overlapping vehicle trips in the backend. Frontend checks type compatibility, active sources, active seats and chronological schedules, but is not an authority for these rules.
5. **`GET /trips/{id}` returns 201.** `TripController.getTripById` should return 200. Frontend accepts successful responses and normalizes GET responses to 200 in its proxy.
6. **Route create ignores `isActive`.** `RouteService.createRoute` always calls `route.setIsActive(true)`. Frontend exposes new routes as active and provides an active toggle only on edit; decide whether to honor the DTO field when creating.
7. **Route transport type cannot be patched.** `RouteUpdateRequest` does not contain it. Frontend disables that field on existing routes and does not send an unsupported change.
8. **Seat coordinate clearing.** Template PATCH treats null as unchanged, so it cannot clear an existing row/column. Frontend leaves an omitted coordinate unchanged. Use explicit presence semantics if clearing coordinates is needed.
9. **Stable validation errors.** Keep `{ status, code, message, violations: [{ field, message }] }` for 400/404/409. The frontend proxy preserves these details. Bulk requests should identify the affected item as well.
10. **Route-stop replacement after trips exist.** Define whether changes affect only future trips; preserve the persisted schedules/fares of existing trips and reject unsafe changes. This is a backend rule, not something route-editor UI can guarantee.

## Existing create/update contract respected

- New trips always use SCHEDULED.
- Trip creation submits schedules for every route stop, at least two stops, plus at least one fare.
- First stop: departure only. Last stop: arrival only. Intermediate arrival follows previous departure; departure cannot precede arrival. Trip departure/arrival match those endpoint stop times exactly.
- UI accepts Vietnamese local time and serializes explicit UTC instants, independent of the browser time zone. Booking times are optional, with close > open when both provided.
- Blank fare cells are omitted, not converted to zero. Positive decimal prices use up to 10 integer and 2 fractional digits, matching the DTO. No price is invented for a missing segment.
- Trip PATCH permits code, booking window and legal status progression only: SCHEDULED → BOARDING → DEPARTED → ARRIVED. Route, vehicle and timetable are not editable. Cancellation and deletion are not offered.
- Template class changes may return 409 after use by a trip. Deletion of referenced entities may return 409; the UI offers confirmation and reports the conflict rather than claiming success.

## Verification

From `project-frontend`:

```text
npx tsc --noEmit
node --test tests/admin-logic.test.mjs
node --test tests/admin.integration.mjs
npm run test:auth
```

Admin integration tests use the real Next route handlers with a local deterministic mock Spring contract. On Windows with Chrome installed at the standard path they also exercise vehicle → section → seat → trip via the actual UI, and capture desktop/mobile images under `.next/admin-qa/`. This validates frontend integration, not PostgreSQL persistence or Spring concurrency rules. No real account or booking data is mutated.

Production build was verified with `next build --webpack` and the existing offline font fixture; default Turbopack hit a worker/font-module startup error in this execution environment. These command/environment differences do not change application source or dependencies.
