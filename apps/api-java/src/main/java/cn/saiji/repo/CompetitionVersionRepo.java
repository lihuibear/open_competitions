package cn.saiji.repo;

import cn.saiji.entity.CompetitionVersion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompetitionVersionRepo extends JpaRepository<CompetitionVersion, Integer> {
  List<CompetitionVersion> findTop10ByCompetitionIdOrderByCreatedAtDesc(Integer competitionId);
}
