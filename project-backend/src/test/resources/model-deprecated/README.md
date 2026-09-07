# Deprecated model archive

The previous entity design used scalar foreign-key fields such as `vehicleId`,
`routeId`, `tripId`, and `bookingId` instead of JPA associations.

The active model now lives under `src/main/java/.../model` and uses
`@ManyToOne` / `@OneToMany`. This directory is deliberately outside the
production source set so the archived definitions cannot be registered as
duplicate JPA entities.

The exact pre-mapping source is available in the conversation history and in
the Git commit preceding the association mapping change where applicable.
