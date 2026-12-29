package cn.saiji.repo;

import cn.saiji.entity.Correction;
import cn.saiji.entity.CorStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CorrectionRepo extends JpaRepository<Correction, Integer> {
  List<Correction> findByStatusOrderByCreatedAtDesc(CorStatus status);

  List<Correction> findTop20ByStatusNotOrderByCreatedAtDesc(CorStatus status);
}
