package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.Booking;
import dev.sondank.projectbackend.dto.booking.BookingShortResponse;
import dev.sondank.projectbackend.model.enums.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {
    Optional<Booking> findByBookingCode(String bookingCode);
    @Query("""
            select new dev.sondank.projectbackend.dto.booking.BookingShortResponse(
                b.id, b.bookingCode, b.user.id, b.status, b.totalAmount,
                b.expiresAt, b.confirmedAt, b.createdAt, b.updatedAt
            )
            from Booking b
            where b.user.id = :userId
            order by b.createdAt desc, b.id desc
            """)
    List<BookingShortResponse> findShortResponsesByUserId(@Param("userId") UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select b
        from Booking b
        where b.id = :bookingId
        """)
    Optional<Booking> findByIdForUpdate(
            @Param("bookingId") UUID bookingId
    );

    @Query("""
        select b.id
        from Booking b
        where b.status = :status
          and b.expiresAt <= :now
        order by b.expiresAt asc
        """)
    List<UUID> findDueBookingIds(
            @Param("status") BookingStatus status,
            @Param("now") Instant now
    );

    @Query(
            value = "SELECT nextval('public.booking_code_seq')",
            nativeQuery = true
    )
    Long nextBookingCodeNumber();
}
