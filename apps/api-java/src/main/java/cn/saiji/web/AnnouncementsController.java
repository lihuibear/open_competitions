package cn.saiji.web;

import cn.saiji.config.WebConfig;
import cn.saiji.service.AnnouncementsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/announcements")
public class AnnouncementsController {

  private final AnnouncementsService announcements;

  public AnnouncementsController(AnnouncementsService announcements) {
    this.announcements = announcements;
  }

  @GetMapping("/latest")
  public Map<String, Object> latest() {
    return announcements.latest();
  }

  @GetMapping("/list")
  public List<Map<String, Object>> list() {
    return announcements.list();
  }

  @Data
  public static class CreateDto {
    @NotBlank @Size(min = 2)
    private String title;
    @NotBlank @Size(min = 2)
    private String body;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> create(@Valid @RequestBody CreateDto dto) {
    return announcements.create(WebConfig.require().id(),
        Map.of("title", nz(dto.getTitle()), "body", nz(dto.getBody())));
  }

  @DeleteMapping("/{id}")
  public Map<String, Object> remove(@PathVariable int id) {
    return announcements.remove(id);
  }

  private static String nz(String s) {
    return s == null ? "" : s;
  }
}
