package cn.saiji.web;

import cn.saiji.config.WebConfig;
import cn.saiji.service.SubmissionsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SubmissionsController {

  private final SubmissionsService submissions;

  public SubmissionsController(SubmissionsService submissions) {
    this.submissions = submissions;
  }

  @Data
  public static class CheckDupDto {
    @NotBlank @Size(min = 2)
    private String name;
    private String abbr;
    private String url;
  }

  @PostMapping("/submissions/check-dup")
  public List<Map<String, Object>> checkDup(@Valid @RequestBody Map<String, Object> dto) {
    return submissions.dupCheck(dto);
  }

  @PostMapping("/submissions")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> create(@RequestBody Map<String, Object> dto) {
    return submissions.create(WebConfig.require().id(), dto);
  }

  @GetMapping("/submissions/mine")
  public List<Map<String, Object>> mine() {
    return submissions.mine(WebConfig.require().id());
  }
}
