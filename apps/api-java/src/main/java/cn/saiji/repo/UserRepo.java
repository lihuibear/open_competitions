package cn.saiji.repo;

import cn.saiji.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepo extends JpaRepository<User, Integer> {
  Optional<User> findByEmail(String email);

  Optional<User> findByPhone(String phone);
}
