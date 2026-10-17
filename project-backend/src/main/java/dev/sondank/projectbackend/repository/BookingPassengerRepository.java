package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.BookingPassenger;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BookingPassengerRepository extends JpaRepository<BookingPassenger, UUID> {
}
