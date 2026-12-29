package cn.saiji.repo;

import cn.saiji.entity.CompetitionCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompetitionCategoryRepo extends JpaRepository<CompetitionCategory, Integer> {
}
