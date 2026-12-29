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
@Table(name = "`CompetitionVersion`")
public class CompetitionVersion {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "competitionId", nullable = false)
  private Integer competitionId;

  @Column(nullable = false)
  private String field;

  @Column(name = "oldValue", columnDefinition = "TEXT")
  private String oldValue;

  @Column(name = "newValue", columnDefinition = "TEXT")
  private String newValue;

  @Column(name = "operatorId", nullable = false)
  private Integer operatorId;

  @Column(name = "fromCorrectionId")
  private Integer fromCorrectionId;

  @Column(name = "createdAt", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();
}
