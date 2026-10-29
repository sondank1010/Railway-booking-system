package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.AppUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    boolean existsByEmail(String email);

    boolean existsByExternalSubject(String externalSubject);

    Optional<AppUser> findByExternalSubject(String externalSubject);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select u
            from AppUser u
            where u.externalSubject = :externalSubject
            """)
    Optional<AppUser> findByExternalSubjectForUpdate(
            @Param("externalSubject") String externalSubject
    );

    /*
     * Một statement INSERT là một transaction ngắn.
     *
     * Không update khi trùng subject hoặc email.
     * Trả 1 nếu insert thành công, 0 nếu gặp unique conflict.
     */
    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO public.app_user (
                id,
                external_subject,
                email,
                first_name,
                last_name,
                phone,
                role,
                status,
                created_at,
                updated_at
            )
            VALUES (
                :id,
                :externalSubject,
                :email,
                :firstName,
                :lastName,
                :phone,
                'USER',
                'ACTIVE',
                :createdAt,
                :createdAt
            )
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int insertProfileIfAbsent(
            @Param("id") UUID id,
            @Param("externalSubject") String externalSubject,
            @Param("email") String email,
            @Param("firstName") String firstName,
            @Param("lastName") String lastName,
            @Param("phone") String phone,
            @Param("createdAt") Instant createdAt
    );
}