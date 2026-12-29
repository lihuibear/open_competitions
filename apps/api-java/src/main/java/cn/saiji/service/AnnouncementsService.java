package cn.saiji.service;

import cn.saiji.config.GlobalExceptionHandler.ApiException;
import cn.saiji.entity.Announcement;
import cn.saiji.entity.User;
import cn.saiji.entity.UserStatus;
import cn.saiji.repo.AnnouncementRepo;
import cn.saiji.repo.NotificationRepo;
import cn.saiji.repo.UserRepo;
import cn.saiji.util.AppUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnouncementsService {

  private final AnnouncementRepo anns;
  private final NotificationRepo notifications;
  private final UserRepo users;

  public AnnouncementsService(AnnouncementRepo anns, NotificationRepo notifications, UserRepo users) {
    this.anns = anns;
    this.notifications = notifications;
    this.users = users;
  }

  public Map<String, Object> latest() {
    return anns.findAll().stream()
        .max((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()))
        .map(a -> {
          Map<String, Object> m = new LinkedHashMap<>();
          m.put("id", a.getId());
          m.put("title", a.getTitle());
          m.put("body", a.getBody());
          m.put("createdAt", AppUtil.d(a.getCreatedAt()));
          return m;
        }).orElse(null);
  }

  public List<Map<String, Object>> list() {
    Map<Integer, String> nick = new HashMap<>();
    for (User u : users.findAll()) nick.put(u.getId(), u.getNickname());
    List<Map<String, Object>> out = new ArrayList<>();
    for (Announcement a : anns.findAll().stream()
        .sorted((x, y) -> y.getCreatedAt().compareTo(x.getCreatedAt())).toList()) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", a.getId());
      m.put("title", a.getTitle());
      m.put("body", a.getBody());
      m.put("author", nick.getOrDefault(a.getAuthorId(), "—"));
      m.put("createdAt", AppUtil.dt(a.getCreatedAt()));
      out.add(m);
    }
    return out;
  }

  /** 发布公告：入库 + 站内通知全员 */
  @Transactional
  public Map<String, Object> create(int adminId, Map<String, String> dto) {
    String title = dto.getOrDefault("title", "").trim();
    String body = dto.getOrDefault("body", "").trim();
    if (title.isEmpty() || body.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "标题和内容不能为空");
    }
    Announcement a = new Announcement();
    a.setTitle(title);
    a.setBody(body);
    a.setAuthorId(adminId);
    a = anns.save(a);
    List<User> all = users.findAll().stream()
        .filter(u -> u.getStatus() != UserStatus.BANNED).toList();
    for (User u : all) {
      cn.saiji.entity.Notification n = new cn.saiji.entity.Notification();
      n.setUserId(u.getId());
      n.setTitle("平台公告：" + title);
      n.setBody(body);
      n.setRelatedType("announcement");
      n.setRelatedId(a.getId());
      notifications.save(n);
    }
    return Map.of("id", a.getId(), "notified", all.size());
  }

  @Transactional
  public Map<String, Object> remove(int id) {
    if (anns.findById(id).isEmpty()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "公告不存在");
    }
    notifications.deleteByRelatedTypeAndRelatedId("announcement", id);
    anns.deleteById(id);
    return Map.of("ok", true);
  }
}
