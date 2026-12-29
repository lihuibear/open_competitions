package cn.saiji.repo;

import cn.saiji.entity.SensitiveWord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SensitiveWordRepo extends JpaRepository<SensitiveWord, Integer> {
  List<SensitiveWord> findByEnabledTrue();

  Optional<SensitiveWord> findByWord(String word);
}
