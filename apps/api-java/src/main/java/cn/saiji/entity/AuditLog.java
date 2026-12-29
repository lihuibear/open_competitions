package cn.saiji.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "`AuditLog`")
public class AuditLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "adminId", nullable = false)
  private Integer adminId;

  @Column(nullable = false)
  private String action;

  @Column(name = "targetType", nullable = false)
  private String targetType;

  @Column(name = "targetId", nullable = false)
  private Integer targetId;

  @Column(name = "`before`", columnDefinition = "JSON")
  private String before;

  @Column(columnDefinition = "JSON")
  private String after;

  @Column(name = "createdAt", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();
}
