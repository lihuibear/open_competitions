package cn.saiji.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "`Category`", uniqueConstraints = @UniqueConstraint(columnNames = {"type", "name"}))
public class Category {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, columnDefinition = "ENUM('STAGE','SUBJECT','TAG')")
  private CatType type;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private Integer sort = 0;

  @Column(nullable = false)
  private Boolean visible = true;
}
