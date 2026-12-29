package cn.saiji.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "`CompetitionCategory`")
@IdClass(CompetitionCategory.Pk.class)
public class CompetitionCategory {
  @Id
  @Column(name = "competitionId")
  private Integer competitionId;

  @Id
  @Column(name = "categoryId")
  private Integer categoryId;

  @Getter
  @Setter
  public static class Pk implements java.io.Serializable {
    private Integer competitionId;
    private Integer categoryId;
  }
}
