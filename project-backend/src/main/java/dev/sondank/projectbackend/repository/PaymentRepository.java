package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.Payment;
import dev.sondank.projectbackend.model.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    boolean existsByBooking_IdAndStatus(UUID bookingId, PaymentStatus paymentStatus);
}
