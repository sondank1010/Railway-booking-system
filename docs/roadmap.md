# Project Roadmap

## Phase 0 — Foundation

- [x] Initialize Spring Boot project
- [x] Configure PostgreSQL
- [x] Configure Maven
- [x] Establish package structure
- [x] Configure environment variables
- [x] Configure HikariCP through Spring Boot datasource
- [x] Add validation
- [x] Add centralized exception handling
- [x] Establish API response/error conventions

## Phase 1 — Database/domain design

- [x] Identify core entities
- [x] Define relationships
- [x] Define primary keys
- [x] Define foreign keys
- [x] Add NOT NULL constraints
- [x] Add UNIQUE constraints
- [x] Add CHECK constraints
- [x] Decide where UUID is appropriate
- [x] Create initial migrations/schema
- [x] Seed development data

## Phase 2 — Basic CRUD

Implement CRUD for core resources.

For each resource:

- [x] Create
- [x] Read
- [x] Update
- [x] Delete/soft delete where appropriate
- [x] DTOs
- [x] Validation
- [x] Exception handling
- [ ] ~~Pagination where appropriate~~
- [ ] ~~Sorting~~
- [ ] ~~Filtering~~

## ~~Phase 3 — Advanced CRUD~~

- [x] ~~Multi-condition filtering~~
- [x] ~~Date-range filtering~~
- [ ] ~~Dynamic Specifications~~
- [x] ~~DTO projections~~
- [ ] ~~Aggregate queries~~
- [ ] ~~Bulk operations where useful~~
- [ ] ~~Search optimization~~
- [ ] ~~Soft-delete strategy where required~~
- [ ] ~~Audit fields~~

## Phase 4 — Booking workflow

- [ ] Search route/trip
- [ ] Select trip
- [ ] View available seats
- [ ] Create temporary reservation if needed
- [ ] Create booking
- [ ] Payment state
- [ ] Confirm booking
- [ ] Generate ticket
- [ ] Cancellation
- [ ] Refund state
- [ ] Booking history

## Phase 5 — Concurrency correctness

Do not start by adding locks.

For each critical invariant:

- [ ] Describe the race condition
- [ ] Determine whether a DB constraint can solve it
- [ ] Determine whether atomic SQL is sufficient
- [ ] Consider optimistic locking
- [ ] Consider pessimistic locking only where appropriate
- [ ] Write a concurrency test
- [ ] Verify correctness under concurrent requests

## Phase 6 — Design patterns

Choose patterns based on actual complexity.

Possible targets:

- [ ] Strategy
- [ ] Factory
- [ ] State
- [ ] Specification
- [ ] Adapter
- [ ] Builder
- [ ] Observer/event

For each pattern document:

- problem
- naive implementation
- why it becomes difficult
- pattern solution
- trade-offs

## Phase 7 — Performance baseline

Before optimization:

- [ ] Choose representative endpoints
- [ ] Generate realistic test data
- [ ] Run baseline load test
- [ ] Record p50/p95/p99
- [ ] Record throughput
- [ ] Record error rate
- [ ] Inspect database queries
- [ ] Inspect connection pool
- [ ] Identify bottlenecks

## Phase 8 — Database optimization

- [ ] Analyze slow queries
- [ ] Use EXPLAIN ANALYZE
- [ ] Add indexes based on query patterns
- [ ] Test composite index ordering
- [ ] Check for N+1
- [ ] Optimize projections
- [ ] Optimize pagination
- [ ] Re-run load tests
- [ ] Compare before/after metrics

## Phase 9 — Redis, if justified

Only implement after identifying a real bottleneck/use case.

Possible:

- [ ] Cache popular trip searches
- [ ] Cache route/schedule data
- [ ] Rate limiting
- [ ] Temporary state
- [ ] Cache invalidation strategy
- [ ] Measure cache hit rate

## Phase 10 — WebSocket, if justified

- [ ] Real-time notifications
- [ ] Booking/payment status updates
- [ ] Connection lifecycle
- [ ] Subscription model
- [ ] Error handling
- [ ] Consider scaling implications

## Phase 11 — Authentication/authorization

Choose one solution.

Possible:

- [ ] Spring Security + JWT
- [ ] Keycloak
- [ ] Another appropriate identity provider

Implement:

- [ ] Authentication
- [ ] Roles
- [ ] Authorization
- [ ] Protected endpoints
- [ ] Ownership checks

## Phase 12 — Testing

- [ ] Unit tests
- [ ] Repository tests
- [ ] Service tests
- [ ] Controller/API tests
- [ ] Integration tests
- [ ] Transaction/concurrency tests
- [ ] Load tests

## Phase 13 — Documentation

- [ ] Architecture diagram
- [ ] ERD
- [ ] API documentation
- [ ] Design-pattern explanation
- [ ] Database/index explanation
- [ ] Concurrency explanation
- [ ] Load-test methodology
- [ ] Before/after performance results
- [ ] Deployment instructions

## Phase 14 — Portfolio polish

- [ ] Docker Compose
- [ ] Production-like configuration
- [ ] CI/CD if appropriate
- [ ] Logging
- [ ] Metrics/observability
- [ ] Clean README
- [ ] Architecture section
- [ ] Performance section
- [ ] Screenshots/demo
- [ ] Interview-ready explanation
