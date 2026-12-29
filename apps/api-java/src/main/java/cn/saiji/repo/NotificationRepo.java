package cn.saiji.repo;

import cn.saiji.entity.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepo extends JpaRepository<Notification, Integer> {
  List<Notification> findTop20ByUserIdOrderByCreatedAtDesc(Integer userId);

  long countByUserIdAndIsReadFalse(Integer userId);

  List<Notification> findByUserIdAndIsReadFalse(Integer userId);

  void deleteByRelatedTypeAndRelatedId(String relatedType, Integer relatedId);
}
