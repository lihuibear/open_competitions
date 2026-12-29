package cn.saiji.web;

import cn.saiji.config.WebConfig;
import cn.saiji.service.CommentsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
public class CommentsController {

  private final CommentsService comments;

  public CommentsController(CommentsService comments) {
    this.comments = comments;
  }

  @Data
  public static class CreateCommentDto {
    @NotBlank(message = "评论内容不能为空")
    @Size(min = 1, message = "评论内容不能为空")
    private String content;
  }

  @PostMapping("/competitions/{id}/comments")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> create(@PathVariable int id, @Valid @RequestBody CreateCommentDto dto) {
    return comments.create(id, WebConfig.require().id(), dto.getContent());
  }

  @PostMapping("/comments/{id}/report")
  public Map<String, Object> report(@PathVariable int id) {
    return comments.report(id);
  }
}
