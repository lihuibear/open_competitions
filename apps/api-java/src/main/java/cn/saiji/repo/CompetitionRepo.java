package cn.saiji.repo;

import cn.saiji.entity.Competition;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompetitionRepo extends JpaRepository<Competition, Integer> {
  List<Competition> findByOfflineFalse();

  List<Competition> findByParentId(Integer parentId);
}
