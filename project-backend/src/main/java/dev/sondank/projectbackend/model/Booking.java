package dev.sondank.projectbackend.model;

import dev.sondank.projectbackend.model.enums.BookingStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "booking")
public class Booking {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;
  private String bookingCode;
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private AppUser user;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  private BookingStatus status;

  @Column(name = "total_amount", precision = 12, scale = 2)
  private BigDecimal totalAmount;

  private java.sql.Timestamp expiresAt;
  private java.sql.Timestamp confirmedAt;
  private java.sql.Timestamp createdAt;
  private java.sql.Timestamp updatedAt;

  @OneToMany(mappedBy = "booking", fetch = FetchType.LAZY)
  private List<BookingPassenger> passengers = new ArrayList<>();

  @OneToMany(mappedBy = "booking", fetch = FetchType.LAZY)
  private List<Ticket> tickets = new ArrayList<>();

  @OneToMany(mappedBy = "booking", fetch = FetchType.LAZY)
  private List<Payment> payments = new ArrayList<>();


}
