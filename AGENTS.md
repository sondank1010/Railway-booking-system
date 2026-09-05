# AGENTS.md — Railway + Bus Booking System

## 1. Project identity

This is a Spring Boot monolithic web application for **railway + bus booking**.

The project is intended to be a strong portfolio/CV project, not merely a basic CRUD demo.

Primary goals:
- Build realistic booking/business workflows.
- Demonstrate advanced CRUD and relational database design.
- Demonstrate PostgreSQL/JPA/Hibernate competence.
- Demonstrate SQL indexing and query optimization.
- Include meaningful concurrency handling where the business actually requires it.
- Include load testing and performance analysis.
- Apply software design patterns appropriately.
- Keep the architecture understandable; do not add infrastructure just to make the project look complex.

## 2. Current architectural direction

Preferred baseline:
- Backend: Java + Spring Boot
- Architecture: Monolith
- API: REST
- ORM: JPA / Hibernate / Spring Data JPA
- Database: PostgreSQL
- Build: Maven
- Redis: optional, only for concrete use cases
- MongoDB: optional, only if a real data model benefits from it
- RabbitMQ/Kafka: currently intentionally excluded unless a genuine asynchronous use case appears

Do not turn the project into microservices merely to demonstrate microservices.

## 3. Important project decisions

### Do not duplicate TicketRush

A previous project, TicketRush, already focuses heavily on:
- Flash-sale traffic
- Redis virtual waiting room
- Redis-based blocking
- Database pessimistic locking
- High-contention seat selection

Therefore this project should NOT become another TicketRush.

Concurrency can still exist, but it should be tied to realistic railway/bus booking scenarios rather than being the project's entire identity.

### RabbitMQ

RabbitMQ was considered and intentionally dropped because the project is a monolith and there is no strong requirement for a message broker at the current stage.

Do not add RabbitMQ just for CV decoration.

### Redis

Redis is acceptable when it solves a concrete problem, for example:
- caching frequently accessed route/schedule data
- short-lived booking/session state
- rate limiting
- temporary data
- notification-related ephemeral state

Redis should not automatically replace PostgreSQL.

### MongoDB

MongoDB may be considered for data that is naturally document-oriented, such as:
- activity/audit logs
- notification payloads
- flexible metadata

However, PostgreSQL JSONB may be preferable if introducing MongoDB would unnecessarily complicate the project.

## 4. Database philosophy

PostgreSQL is the source of truth for transactional booking data.

Prefer:
- UUID identifiers where public identifiers should not expose sequential database IDs.
- Foreign keys.
- CHECK constraints.
- UNIQUE constraints.
- NOT NULL constraints.
- Appropriate ENUM/domain modelling.
- Explicit transaction boundaries.
- Correct indexes based on real query patterns.

Do not create indexes blindly. Every important index should have a reason connected to an actual query/workload.

Think about:
- composite indexes
- column order in composite indexes
- selectivity
- covering/index-only opportunities where appropriate
- EXPLAIN / EXPLAIN ANALYZE
- avoiding N+1 queries
- pagination
- query shape

## 5. Booking/concurrency philosophy

Booking is transactional.

Potential race conditions should be identified first, then solved with the least complicated mechanism that is correct.

Possible mechanisms:
- database constraints
- transactions
- optimistic locking
- pessimistic locking
- atomic SQL updates
- idempotency

Do not introduce distributed locks unless there is a demonstrated need.

For high-contention resources, database-level correctness is more important than adding Redis locks.

## 6. CRUD philosophy

CRUD is the foundation, not the final feature.

A good implementation should demonstrate:
- filtering
- sorting
- pagination
- validation
- partial/full updates where appropriate
- soft deletion where business rules require it
- transaction handling
- relationship management
- bulk operations where justified
- optimized queries
- database constraints
- proper error handling

## 7. Design patterns

Design patterns are a project requirement, but patterns must solve actual problems.

Potentially useful patterns:
- Strategy
- Factory Method / Factory
- Template Method
- Builder
- Adapter
- Observer / event-driven approach where useful
- Specification pattern for dynamic filtering
- State pattern if booking/payment lifecycle becomes complex

Avoid adding patterns merely to increase the number of patterns.

## 8. Performance/load testing

Load testing is an important differentiator.

The project should eventually measure:
- response time
- throughput
- error rate
- concurrent users
- database behavior
- connection pool behavior
- CPU/memory
- query performance

A useful workflow is:

1. Establish baseline.
2. Load test representative endpoints.
3. Identify bottlenecks.
4. Optimize.
5. Run the same test again.
6. Compare results.

Possible tools include k6, JMeter, or Gatling.

Do not claim performance improvements without measurements.

## 9. Code quality rules

Prefer:
- clear package boundaries
- DTOs between API and persistence layers
- service-layer business logic
- repository-layer database access
- validation at API boundaries
- centralized exception handling
- meaningful domain names
- small cohesive services

Avoid:
- business logic in controllers
- exposing JPA entities directly as the API contract
- unnecessary abstractions
- premature microservices
- speculative infrastructure
- giant service classes

## 10. When changing architecture

Before adding a technology, answer:

1. What concrete problem does it solve?
2. Why can't PostgreSQL/Spring already solve it?
3. What operational complexity does it introduce?
4. Can the benefit be demonstrated through tests/metrics?
5. Does it make the project meaningfully stronger for a portfolio/interview?

If the answer is weak, do not add the technology.
