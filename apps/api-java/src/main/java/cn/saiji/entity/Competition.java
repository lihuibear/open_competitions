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
@Table(name = "`Competition`")
public class Competition {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(nullable = false)
  private String name;

  private String abbr;

  private Integer edition;

  @Column(name = "parentId")
  private Integer parentId;

  @Column(nullable = false)
  private String organizer;

  @Column(nullable = false)
  private String url;

  @Column(name = "signupUrl")
  private String signupUrl;

  @Column(nullable = false)
  private String level;

  @Column(name = "enrollStart")
  private LocalDateTime enrollStart;

  @Column(name = "enrollEnd")
  private LocalDateTime enrollEnd;

  @Column(name = "compStart")
  private LocalDateTime compStart;

  @Column(name = "compEnd")
  private LocalDateTime compEnd;

  @Column(nullable = false)
  private Integer fee = 0;

  private String target;

  @Column(nullable = false, columnDefinition = "TEXT")
  private String content;

  private String awards;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, columnDefinition = "ENUM('ADMIN','USER') DEFAULT 'ADMIN'")
  private CompSource source = CompSource.ADMIN;

  @Column(name = "submitterId")
  private Integer submitterId;

  @Column(nullable = false)
  private Boolean offline = false;

  @Column(nullable = false)
  private Integer views = 0;

  @Column(name = "createdAt", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  @Column(name = "updatedAt", nullable = false)
  private LocalDateTime updatedAt = LocalDateTime.now();
}
