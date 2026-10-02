package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.Station;
import dev.sondank.projectbackend.dto.station.StationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface StationRepository extends JpaRepository<Station, UUID> {

    @Query(value = """
            select new dev.sondank.projectbackend.dto.station.StationResponse(
                s.id, s.code, s.name, s.stationType, s.address, s.city,
                s.isActive, s.createdAt, s.updatedAt
            )
            from Station s
            where (cast(:city as String) is null
                   or lower(s.city) = lower(cast(:city as String)))
              and (cast(:status as Boolean) is null or s.isActive = :status)
              and (cast(:code as String) is null
                   or lower(s.code) = lower(cast(:code as String)))
              and (cast(:keyword as String) is null
                   or lower(s.code) like concat('%', lower(cast(:keyword as String)), '%')
                   or lower(s.name) like concat('%', lower(cast(:keyword as String)), '%')
                   or lower(s.address) like concat('%', lower(cast(:keyword as String)), '%')
                   or lower(s.city) like concat('%', lower(cast(:keyword as String)), '%'))
            """, countQuery = """
            select count(s)
            from Station s
            where (cast(:city as String) is null
                   or lower(s.city) = lower(cast(:city as String)))
              and (cast(:status as Boolean) is null or s.isActive = :status)
              and (cast(:code as String) is null
                   or lower(s.code) = lower(cast(:code as String)))
              and (cast(:keyword as String) is null
                   or lower(s.code) like concat('%', lower(cast(:keyword as String)), '%')
                   or lower(s.name) like concat('%', lower(cast(:keyword as String)), '%')
                   or lower(s.address) like concat('%', lower(cast(:keyword as String)), '%')
                   or lower(s.city) like concat('%', lower(cast(:keyword as String)), '%'))
            """)
    Page<StationResponse> searchStations(
            @Param("keyword") String keyword,
            @Param("city") String city,
            @Param("status") Boolean status,
            @Param("code") String code,
            Pageable pageable
    );

    boolean existsByCode(String code);
}
