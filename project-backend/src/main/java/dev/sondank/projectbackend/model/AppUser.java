package dev.sondank.projectbackend.model;


import jakarta.persistence.*;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import dev.sondank.projectbackend.model.enums.AppUserRole;
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "app_user")
public class AppUser {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;
  @Column(name = "external_subject", length = 150, unique = true)
  private String externalSubject;
  @Column(nullable = false, length = 255, unique = true)
  private String email;
  @Column(length = 30)
  private String phone;
  @Column(nullable = false, length = 150)
  private String firstName;
  @Column(nullable = false, length = 150)
  private String lastName;
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private AppUserStatus status;
  @Column(nullable = false)
  private Instant createdAt;
  private Instant updatedAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "role", nullable = false, length = 20)
  private AppUserRole role = AppUserRole.USER;

  @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
  private List<Booking> bookings = new ArrayList<>();

}
