package cn.saiji.repo;

import cn.saiji.entity.SystemConfig;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemConfigRepo extends JpaRepository<SystemConfig, Integer> {
  Optional<SystemConfig> findByKey(String key);
}
