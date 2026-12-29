package cn.saiji.repo;

import cn.saiji.entity.CatType;
import cn.saiji.entity.Category;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepo extends JpaRepository<Category, Integer> {
  List<Category> findByNameIn(List<String> names);

  List<Category> findByTypeAndName(CatType type, String name);

  List<Category> findByTypeAndNameIn(CatType type, List<String> names);
}
