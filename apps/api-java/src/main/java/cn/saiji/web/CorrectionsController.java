package cn.saiji.web;

import cn.saiji.config.WebConfig;
import cn.saiji.service.CorrectionsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CorrectionsController {

  private final CorrectionsService corrections;

  public CorrectionsController(CorrectionsService corrections) {
    this.corrections = corrections;
  }

  @Data
  public static class CreateCorrectionDto {
    @NotBlank(message = "不支持修正该字段")
    private String field;

    @NotBlank(message = "请填写建议内容")
    @Size(min = 1, message = "请填写建议内容")
    private String newValue;

    @NotBlank(message = "依据必填：请附来源链接或说明")
    @Size(min = 5, message = "依据必填：请附来源链接或说明")
    private String evidence;
  }

  @PostMapping("/competitions/{id}/corrections")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> create(@PathVariable int id, @Valid @RequestBody CreateCorrectionDto dto) {
    return corrections.create(id, WebConfig.require().id(),
        Map.of("field", dto.getField(), "newValue", dto.getNewValue(), "evidence", dto.getEvidence()));
  }
}
