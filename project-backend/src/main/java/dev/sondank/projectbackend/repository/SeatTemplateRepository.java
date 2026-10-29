package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.SeatTemplate;
import dev.sondank.projectbackend.dto.vehiclesection.SeatResponse;
import dev.sondank.projectbackend.model.enums.SeatType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SeatTemplateRepository extends JpaRepository<SeatTemplate, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SeatTemplate s where s.id = :id")
    Optional<SeatTemplate> findByIdForUpdate(@Param("id") UUID id);

    @Query(value = """
        select new dev.sondank.projectbackend.dto.vehiclesection.SeatResponse(
            s.id, s.section.id, s.seatLabel, s.seatClass, s.seatType,
            s.rowNumber, s.columnNumber, s.isActive
        )
        from SeatTemplate s
        where s.section.id = :sectionId
          and (cast(:seatLabel as String) is null
               or lower(s.seatLabel) = lower(cast(:seatLabel as String)))
          and (cast(:seatClass as String) is null
               or lower(s.seatClass) = lower(cast(:seatClass as String)))
          and (cast(:active as Boolean) is null or s.isActive = :active)
          and (cast(:seatType as String) is null or s.seatType = :seatType)
        """, countQuery = """
        select count(s)
        from SeatTemplate s
        where s.section.id = :sectionId
          and (cast(:seatLabel as String) is null
               or lower(s.seatLabel) = lower(cast(:seatLabel as String)))
          and (cast(:seatClass as String) is null
               or lower(s.seatClass) = lower(cast(:seatClass as String)))
          and (cast(:active as Boolean) is null or s.isActive = :active)
          and (cast(:seatType as String) is null or s.seatType = :seatType)
        """)
    Page<SeatResponse> findSeatsInSection(
            @Param("sectionId") UUID sectionId,
            @Param("seatLabel") String seatLabel,
            @Param("seatClass") String seatClass,
            @Param("active") Boolean active,
            @Param("seatType") SeatType seatType,
            Pageable pageable
    );

    //IdNot(seatId) rất quan trọng: VD: khi update seat A01 hiện tại,
    // query phải bỏ qua chính seat đó; nếu không nó luôn báo trùng với chính nó.-> Sẽ không update được, nếu trùng với chính nó.

    boolean existsBySection_IdAndSeatLabelAndIdNot(
            UUID sectionId,
            String seatLabel,
            UUID seatId
    );

    boolean existsBySection_IdAndRowNumberAndColumnNumberAndIdNot(
            UUID sectionId,
            int rowNumber,
            int columnNumber,
            UUID seatId
    );
    boolean existsBySection_IdAndSeatLabel(UUID sectionId, @NotBlank @Size(max = 20) String seatLabel);

    @Query("""
        select s
        from SeatTemplate s
        join fetch s.section section
        where section.vehicle.id = :vehicleId
          and s.isActive = true
        order by section.displayOrder, s.seatLabel
        """)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<SeatTemplate> findActiveSeatsByVehicleId(
            @Param("vehicleId") UUID vehicleId
    );
}
