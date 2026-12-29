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
@Table(name = "`Submission`")
public class Submission {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "submitterId", nullable = false)
  private Integer submitterId;

  /** JSON 字符串（payload / dupResult） */
  @Column(nullable = false, columnDefinition = "JSON")
  private String payload;

  @Column(columnDefinition = "JSON")
  private String dupResult;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, columnDefinition = "ENUM('PENDING','APPROVED','REJECTED') DEFAULT 'PENDING'")
  private SubStatus status = SubStatus.PENDING;

  @Column(name = "rejectReason")
  private String rejectReason;

  @Column(name = "reviewerId")
  private Integer reviewerId;

  @Column(name = "createdAt", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();
}
