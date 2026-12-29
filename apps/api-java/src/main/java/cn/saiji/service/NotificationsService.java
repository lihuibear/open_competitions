package cn.saiji.service;

import cn.saiji.entity.Notification;
import cn.saiji.repo.NotificationRepo;
import cn.saiji.util.AppUtil;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class NotificationsService {

  private final NotificationRepo repo;

  public NotificationsService(NotificationRepo repo) {
    this.repo = repo;
  }

  public void push(int userId, String title, String body, String relatedType, Integer relatedId) {
    Notification n = new Notification();
    n.setUserId(userId);
    n.setTitle(title);
    n.setBody(body);
    n.setRelatedType(relatedType);
    n.setRelatedId(relatedId);
    repo.save(n);
  }

  public Map<String, Object> list(int userId) {
    List<Notification> items = repo.findTop20ByUserIdOrderByCreatedAtDesc(userId);
    long unread = repo.countByUserIdAndIsReadFalse(userId);
    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("unread", (int) unread);
    resp.put("items", items.stream().map(n -> {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", n.getId());
      m.put("title", n.getTitle());
      m.put("body", n.getBody());
      m.put("isRead", n.getIsRead());
      m.put("createdAt", AppUtil.dt(n.getCreatedAt()));
      return m;
    }).toList());
    return resp;
  }

  public Map<String, Object> markAllRead(int userId) {
    for (Notification n : repo.findByUserIdAndIsReadFalse(userId)) {
      n.setIsRead(true);
      repo.save(n);
    }
    return Map.of("ok", true);
  }
}
