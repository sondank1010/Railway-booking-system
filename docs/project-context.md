# Project Context

## Background

The user is developing a third portfolio project after having worked on TicketRush and a Railway project.

The chosen direction is a **combined Railway + Bus Booking System**, implemented primarily as a Spring Boot monolith.

The project should feel like a realistic production-oriented booking system while remaining manageable for a student project.

## Why this project

The project should demonstrate things that are different from TicketRush.

TicketRush already demonstrated:
- flash-sale traffic
- virtual waiting room
- Redis
- concurrency
- pessimistic locking
- high-contention seat selection

Therefore this project should emphasize:
- advanced CRUD
- relational modelling
- SQL/PostgreSQL
- query optimization
- indexing
- business workflows
- design patterns
- load testing
- maintainable Spring architecture

Concurrency is still relevant, but it is a supporting engineering concern rather than the project's main selling point.

## Core business domain

Likely domain areas:

- User
- Customer
- Driver / staff where applicable
- Vehicle
- Train
- Bus
- Station
- Route
- Trip / Schedule
- Seat
- Booking
- Booking item / passenger
- Payment
- Ticket
- Cancellation / refund
- Notification
- Audit/activity log

The exact domain model should be refined before implementation rather than assuming every entity is required.

## Important modelling idea

A common abstraction can represent transport while allowing concrete vehicle types.

For example:

Vehicle
- Bus
- Train

But do not force inheritance into JPA simply because Java inheritance exists. Choose between:
- interface
- abstract class
- composition
- JPA inheritance

based on the actual domain and persistence requirements.

## Booking lifecycle

A realistic lifecycle can eventually include states such as:

SEARCHED
-> SELECTED
-> PENDING_PAYMENT
-> CONFIRMED
-> CANCELLED
-> COMPLETED

The exact states should be determined from business rules.

State transitions are a good candidate for a State pattern if the lifecycle becomes sufficiently complex.

## Database

PostgreSQL is the preferred primary database.

Important topics to demonstrate:
- UUID
- constraints
- foreign keys
- unique constraints
- check constraints
- indexes
- composite indexes
- transactions
- isolation
- query plans
- pagination
- aggregation
- joins
- locking where needed

The user has already reviewed MySQL SQL concepts such as:
- JOIN
- GROUP BY
- ORDER BY
- HAVING
- INSERT
- constraints

Those concepts generally transfer to PostgreSQL, while PostgreSQL-specific topics include UUID, schemas, sequences/serial/identity, JSONB, and PostgreSQL-specific indexing/features.

## PostgreSQL IDs

Sequential IDs such as SERIAL/IDENTITY are database-generated sequences. Deleting a row does not cause the sequence to reuse that number.

For public-facing identifiers, UUID is often preferable because it avoids exposing predictable sequential identifiers.

However, UUID is not automatically better for every internal table. Use it when it has a concrete benefit.

## Connection pool

Spring Boot normally uses HikariCP automatically when configured through the normal datasource setup.

Application code should generally NOT manually open and close a database connection for every repository operation.

Typical flow:

Controller
-> Service
-> Repository
-> Hibernate/JPA
-> HikariCP
-> PostgreSQL

Connection acquisition/release is managed by the framework/pool.

## Hibernate/JPA

The project should understand:
- entity mapping
- relationships
- lazy/eager loading
- persistence context
- dirty checking
- transactions
- JPQL/HQL
- native SQL when justified
- optimistic locking
- pessimistic locking
- N+1 query problems

Do not use HQL/JPQL just to show that it exists. Use it where it produces a useful query.

## Redis

Redis is optional.

Potential uses:
- caching popular route/schedule searches
- short-lived data
- rate limiting
- temporary booking information
- notifications/ephemeral state

Redis is not the primary transactional database.

## WebSocket

WebSocket may be useful for:
- live booking status
- payment status
- real-time notifications
- trip/service status updates

WebSocket connections are long-lived compared with ordinary REST requests. Do not describe REST as something that needs to be "turned off"; a normal HTTP server handles requests as they arrive.

If WebSocket is added, consider:
- connection lifecycle
- subscriptions
- backpressure
- horizontal scaling
- Redis pub/sub only if multiple application instances require coordination

## Authentication

Previously considered:
- Supabase Auth
- Keycloak
- Firebase Auth

Keycloak and Supabase Auth can overlap in the authentication/identity-management role.

For this project, authentication technology should be selected based on:
- complexity
- deployment requirements
- learning value
- whether role-based access is required

Do not add Keycloak only because it sounds more advanced.

## Payments

Payment integration should use a sandbox/test provider where possible.

The system should model payment state independently from booking state.

Important concept:
- payment success does not simply mean "set booking confirmed" without considering idempotency and transaction boundaries.

## Notifications

Notifications may be persisted in PostgreSQL if users need:
- notification history
- read/unread status
- auditing

WebSocket can deliver the notification in real time, while the database can remain the durable source.

## Cron jobs

Scheduled jobs can be useful for:
- expiring unpaid bookings
- cancelling stale reservations
- cleaning temporary records
- sending scheduled notifications
- reconciliation tasks

Spring's scheduling support can be used instead of a Linux cron job for application-level tasks.

## Advanced CRUD

The project should not stop at:
GET / POST / PUT / DELETE.

Useful advanced CRUD:
- filtering by multiple fields
- pagination
- sorting
- date-range queries
- status filtering
- dynamic Specifications
- projections
- aggregate queries
- bulk operations
- soft delete
- audit information
- validation
- optimistic concurrency for editable resources

## Performance

The project should eventually include a measurable load-testing section.

Potential endpoints:
- search trips
- search schedules
- view available seats
- create booking
- payment callback
- booking history

Measure before and after:
- p50/p95/p99 latency
- throughput
- error rate
- DB query count
- DB execution time
- connection pool utilization

## Current philosophy

The project should be:
- realistic
- measurable
- technically defensible
- understandable in an interview
- different from TicketRush
- not overloaded with technologies
