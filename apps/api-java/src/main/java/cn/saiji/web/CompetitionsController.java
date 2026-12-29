package cn.saiji.web;

import cn.saiji.config.WebConfig;
import cn.saiji.service.CompetitionsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.HashMap;
import java.util.Map;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CompetitionsController {

  private final CompetitionsService comps;

  public CompetitionsController(CompetitionsService comps) {
    this.comps = comps;
  }

  @GetMapping("/competitions")
  public Map<String, Object> list(@RequestParam Map<String, String> query) {
    return comps.list(query);
  }

  @GetMapping("/competitions/{id}")
  public Map<String, Object> detail(@PathVariable int id) {
    return comps.detail(id);
  }

  @Data
  public static class CreateCompetitionDto {
    @NotBlank @Size(min = 4)
    private String name;
    private String abbr;
    @NotBlank
    private String organizer;
    @NotBlank
    private String url;
    private String signupUrl;
    @NotNull
    private java.util.List<String> stages;
    @NotNull
    private java.util.List<String> subjects;
    private java.util.List<String> tags;
    @NotBlank
    private String level;
    private String enrollStart;
    private String enrollEnd;
    private String compStart;
    private String compEnd;
    private Integer fee;
    private String target;
    @NotBlank
    private String content;
    private String awards;
    private Integer edition;
    private Integer parentId;
  }

  @PostMapping("/competitions")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> create(@Valid @RequestBody CreateCompetitionDto dto) {
    Map<String, Object> m = new HashMap<>();
    m.put("name", dto.getName());
    m.put("abbr", dto.getAbbr());
    m.put("organizer", dto.getOrganizer());
    m.put("url", dto.getUrl());
    m.put("signupUrl", dto.getSignupUrl());
    m.put("stages", dto.getStages());
    m.put("subjects", dto.getSubjects());
    m.put("tags", dto.getTags());
    m.put("level", dto.getLevel());
    m.put("enrollStart", dto.getEnrollStart());
    m.put("enrollEnd", dto.getEnrollEnd());
    m.put("compStart", dto.getCompStart());
    m.put("compEnd", dto.getCompEnd());
    m.put("fee", dto.getFee());
    m.put("target", dto.getTarget());
    m.put("content", dto.getContent());
    m.put("awards", dto.getAwards());
    m.put("edition", dto.getEdition());
    m.put("parentId", dto.getParentId());
    return comps.create(m);
  }
}
