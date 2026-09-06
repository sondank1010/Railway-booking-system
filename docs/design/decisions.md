# Architecture Decision Record

## ADR-001 — Use a monolith

### Decision
Use a Spring Boot monolith.

### Reason
The project is intended to demonstrate backend engineering, database design, advanced CRUD, patterns, and performance without unnecessary distributed-system complexity.

### Rejected
Microservices at this stage.

---

## ADR-002 — PostgreSQL as primary database

### Decision
Use PostgreSQL as the transactional source of truth.

### Reason
The booking domain is strongly relational and transactional.

PostgreSQL also provides useful advanced topics:
- UUID
- constraints
- JSONB
- indexing
- query planning
- transactions
- locking

---

## ADR-003 — Do not add RabbitMQ by default

### Decision
RabbitMQ is excluded unless a concrete asynchronous workflow appears.

### Reason
The application does not currently require a message broker, and adding one would increase operational complexity without necessarily improving the architecture.

---

## ADR-004 — Redis is optional infrastructure

### Decision
Use Redis only for concrete workloads such as caching, rate limiting, or ephemeral state.

### Reason
Redis should complement PostgreSQL rather than replace transactional storage.

---

## ADR-005 — Avoid making concurrency the main project theme

### Decision
Concurrency is a supporting concern.

### Reason
TicketRush already demonstrates high-contention concurrency, Redis queueing, and pessimistic locking. Repeating the same architecture would make the portfolio projects less diverse.

---

## ADR-006 — Use UUID selectively

### Decision
Use UUID for identifiers where public/non-predictable identifiers are useful.

### Reason
Sequential database IDs are easy to enumerate. UUIDs avoid that property.

### Caveat
UUID is not automatically superior for every internal table. Consider index size, locality, and actual requirements.

---

## ADR-007 — Measure performance before optimizing

### Decision
Use load testing and database profiling to drive optimization.

### Reason
Indexing, caching, connection-pool tuning, and query changes should be justified by evidence.

---

## ADR-008 — Keep MongoDB optional

### Decision
Only introduce MongoDB if a document-oriented use case genuinely benefits from it.

### Candidate use cases
- flexible activity logs
- notification payloads
- metadata

### Alternative
PostgreSQL JSONB may be sufficient.

---

## ADR-009 — WebSocket is optional

### Decision
Use WebSocket only for features that benefit from server push.

### Candidate use cases
- real-time notifications
- booking status
- payment status
- trip status

REST remains the normal request/response API.

---

## ADR-010 — Patterns must have a reason

### Decision
Use design patterns when they solve concrete design problems.

### Reason
The project requires patterns, but artificial pattern usage would make the code worse and harder to explain during interviews.
