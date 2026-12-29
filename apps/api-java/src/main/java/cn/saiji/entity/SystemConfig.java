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
@Table(name = "`SystemConfig`")
public class SystemConfig {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(nullable = false, unique = true)
  private String key;

  @Column(columnDefinition = "TEXT")
  private String value;

  @Column(name = "updatedAt", nullable = false)
  private LocalDateTime updatedAt = LocalDateTime.now();
}
