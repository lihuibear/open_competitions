package cn.saiji.repo;

import cn.saiji.entity.DailyStat;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyStatRepo extends JpaRepository<DailyStat, String> {
}
