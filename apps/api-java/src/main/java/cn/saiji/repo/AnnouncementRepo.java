package cn.saiji.repo;

import cn.saiji.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnouncementRepo extends JpaRepository<Announcement, Integer> {
}
