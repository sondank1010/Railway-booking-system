# Architecture Plan

## Target architecture

Start as a modular monolith.

```text
Client
  |
  v
REST Controller
  |
  v
Application / Service Layer
  |
  +-------------------+
  |                   |
  v                   v
Domain logic       Repository
                       |
                       v
                   PostgreSQL
```

Optional infrastructure:

```text
                    +--> Redis
                    |
Application --------+--> Payment provider
                    |
                    +--> WebSocket clients
```

Do not introduce each component until there is a concrete use case.

## Suggested package organization

One possible structure:

```text
com.example.booking
├── common
│   ├── exception
│   ├── response
│   └── validation
├── auth
├── user
├── vehicle
├── route
├── schedule
├── station
├── seat
├── booking
├── payment
├── notification
└── audit
```

Feature-oriented packaging is preferred over putting every controller/service/repository into global folders.

For example:

```text
booking/
├── BookingController
├── BookingService
├── BookingRepository
├── dto/
├── entity/
└── mapper/
```

THII SHOULD BE RECONSIDERED AS I PREFER TRADITIONAL STRUCTURE

## Layer responsibilities

### Controller

Responsible for:
- HTTP contract
- request validation
- authentication/authorization boundary
- translating request DTOs into service calls
- returning appropriate responses

Should not contain complex business logic.

### Service

Responsible for:
- business rules
- transaction boundaries
- orchestration
- domain decisions
- calling repositories and external services

### Repository

Responsible for:
- persistence
- query definitions
- Specifications/projections where appropriate

### DTO

API contracts should normally use DTOs rather than exposing persistence entities directly.

## Transaction boundaries

Use `@Transactional` around business operations that must be atomic.

Examples:
- creating a booking
- cancelling a booking
- confirming payment
- releasing an expired reservation

Avoid putting `@Transactional` indiscriminately on every method.

## Concurrency

First identify the invariant.

Example:

> A seat cannot be confirmed for two bookings on the same trip.

Possible solutions:
1. Database uniqueness constraint where the model permits it.
2. Transaction + atomic update.
3. Optimistic locking.
4. Pessimistic locking for high-contention cases.

Choose the simplest solution that guarantees correctness.

## Index strategy

Indexes should follow real query patterns.

Examples of candidate query patterns:
- find trips by route + departure date
- find schedules by station + date
- find bookings by customer + created date
- find bookings by status
- find available seats by trip

Possible composite index:

```sql
CREATE INDEX idx_trip_route_departure
ON trip(route_id, departure_time);
```

But the actual index should be based on the final schema and measured query workload.

Use:

```sql
EXPLAIN ANALYZE ...
```

to validate assumptions.

## Dynamic filtering

If trip/search CRUD requires many optional filters, consider Spring Data JPA Specifications.

Example conceptual filters:
- origin
- destination
- departure date
- vehicle type
- minimum price
- maximum price
- status

This can be used as a meaningful example of the Specification pattern.

## Design patterns

Potential mapping:

| Pattern | Potential use |
|---|---|
| Strategy | Pricing/payment/seat allocation strategies |
| Factory | Creating vehicle/service implementations |
| State | Booking lifecycle |
| Specification | Dynamic search/filter conditions |
| Builder | Complex DTO/domain construction |
| Adapter | External payment/provider integration |
| Observer/event | Notification side effects |

Use only patterns that simplify a real problem.

## Caching

If Redis is introduced:

```text
Client
  |
REST
  |
Service
  |
  +--> Redis cache
  |
  +--> PostgreSQL
```

Caching rules:
- define TTL
- define invalidation
- distinguish cache miss from database absence
- never rely on cache as the sole source of truth for critical booking state

## WebSocket architecture

For a single application instance:

```text
Booking Service
     |
     v
WebSocket broker
     |
     v
Connected clients
```

If the application is later horizontally scaled:

```text
Instance A ----+
               |
Instance B ----+--> Redis Pub/Sub / broker
               |
Instance C ----+
```

Do not build the distributed version before it is needed.

## Load testing architecture

A useful benchmark pipeline:

```text
k6/JMeter
    |
    v
Spring Boot API
    |
    +--> HikariCP
    |
    v
PostgreSQL
```

Record:
- request rate
- latency percentiles
- errors
- DB metrics
- JVM metrics

Then optimize the actual bottleneck.
