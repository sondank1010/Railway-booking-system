package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.AppUser;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, UUID> {
    boolean existsByEmail(String email);

    boolean existsByExternalSubject(@Size(max = 150, message = "External subject must not exceed 150 characters") String s);
}
