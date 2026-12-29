package cn.saiji.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "`Correction`")
public class Correction {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "competitionId", nullable = false)
  private Integer competitionId;

  @Column(name = "submitterId", nullable = false)
  private Integer submitterId;

  @Column(nullable = false)
  private String field;

  @Column(name = "oldValue", nullable = false, columnDefinition = "TEXT")
  private String oldValue;

  @Column(name = "newValue", nullable = false, columnDefinition = "TEXT")
  private String newValue;

  @Column(nullable = false, columnDefinition = "TEXT")
  private String evidence;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, columnDefinition = "ENUM('PENDING','ADOPTED','PARTIALLY_ADOPTED','REJECTED') DEFAULT 'PENDING'")
  private CorStatus status = CorStatus.PENDING;

  @Column(name = "rejectReason")
  private String rejectReason;

  @Column(name = "reviewerId")
  private Integer reviewerId;

  @Column(name = "createdAt", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();
}
