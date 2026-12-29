package cn.saiji.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "`DailyStat`")
public class DailyStat {
  @Id
  @Column(nullable = false, length = 191)
  private String date;

  @Column(nullable = false)
  private Integer visits = 0;

  @Column(nullable = false)
  private Integer registers = 0;
}
