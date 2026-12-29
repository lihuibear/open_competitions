package cn.saiji.repo;

import cn.saiji.entity.EmailBlocklist;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailBlocklistRepo extends JpaRepository<EmailBlocklist, Integer> {
  Optional<EmailBlocklist> findByDomain(String domain);
}
