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
@Table(name = "`Comment`")
public class Comment {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "competitionId", nullable = false)
  private Integer competitionId;

  @Column(name = "userId", nullable = false)
  private Integer userId;

  @Column(nullable = false, columnDefinition = "TEXT")
  private String content;

  @Column(name = "filteredContent", columnDefinition = "TEXT")
  private String filteredContent;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, columnDefinition = "ENUM('APPROVED','PENDING','BLOCKED','FLAGGED')")
  private CommentStatus status;

  @Column(name = "blockedReason")
  private String blockedReason;

  @Column(nullable = false)
  private Integer reports = 0;

  @Column(name = "createdAt", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();
}
