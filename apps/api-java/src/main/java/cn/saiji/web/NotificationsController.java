package cn.saiji.web;

import cn.saiji.config.WebConfig;
import cn.saiji.service.NotificationsService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationsController {

  private final NotificationsService notifications;

  public NotificationsController(NotificationsService notifications) {
    this.notifications = notifications;
  }

  @GetMapping("/notifications")
  public Map<String, Object> list() {
    return notifications.list(WebConfig.require().id());
  }

  @PutMapping("/notifications/read")
  public Map<String, Object> markAllRead() {
    return notifications.markAllRead(WebConfig.require().id());
  }
}
