package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.Payment;
import dev.sondank.projectbackend.model.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    boolean existsByBooking_IdAndStatus(UUID bookingId, PaymentStatus paymentStatus);

    @Query("""
    select p from Payment p
    where p.booking.id = :bookingId
""")
    List<Payment> findAllPaymentsByBookingId(@Param("bookingId")UUID bookingId);

    @Query("""
    select p.booking.id
    from Payment p
    where p.id = :paymentId
    """)
    Optional<UUID> findBookingIdByPaymentId(
            @Param("paymentId") UUID paymentId
    );
}
