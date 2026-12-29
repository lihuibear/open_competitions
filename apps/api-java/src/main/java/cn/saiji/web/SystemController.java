package cn.saiji.web;

import cn.saiji.config.GlobalExceptionHandler.ApiException;
import cn.saiji.service.SystemService;
import jakarta.validation.constraints.Email;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/settings")
public class SystemController {

  private final SystemService system;

  public SystemController(SystemService system) {
    this.system = system;
  }

  @GetMapping("/smtp")
  public Map<String, Object> getSmtp() {
    return system.smtpForAdmin();
  }

  @PutMapping("/smtp")
  public Map<String, Object> saveSmtp(@RequestBody Map<String, Object> dto) {
    if (dto.get("host") == null || String.valueOf(dto.get("host")).length() < 3
        || dto.get("user") == null || String.valueOf(dto.get("user")).length() < 3) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "host and user are required");
    }
    return system.saveSmtp(dto);
  }

  public static class TestMailDto {
    @Email(message = "收件邮箱格式不正确")
    private String to;

    public String getTo() {
      return to;
    }

    public void setTo(String to) {
      this.to = to;
    }
  }

  @PostMapping("/smtp/test")
  public Map<String, Object> testSmtp(@RequestBody TestMailDto dto) {
    SystemService.Smtp cfg = system.smtp();
    if (cfg == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "尚未配置 SMTP，请先保存配置");
    }
    try {
      system.sendMail(cfg, dto.getTo(), "赛集 CompetitionHub · 邮件配置测试",
          "这是一封后台「邮件设置」发出的测试邮件，收到即说明 SMTP 配置正确。");
    } catch (Exception e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "发送失败：" + e.getMessage());
    }
    return Map.of("message", "测试邮件已发送至 " + dto.getTo() + "，请查收（含垃圾箱）");
  }
}
