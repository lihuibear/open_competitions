package cn.saiji.web;

import cn.saiji.config.WebConfig;
import cn.saiji.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

  private final AuthService auth;

  public AuthController(AuthService auth) {
    this.auth = auth;
  }

  @Data
  public static class SendEmailCodeDto {
    @Email(message = "邮箱格式不正确")
    private String email;
  }

  @Data
  public static class RegisterDto {
    @NotBlank(message = "nickname should not be empty")
    private String nickname;

    @Email(message = "邮箱格式不正确")
    private String email;

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Pattern(regexp = "^\\d{6}$", message = "请输入 6 位邮箱验证码")
    private String code;

    @NotBlank(message = "password should not be empty")
    @Size(min = 8, message = "密码至少 8 位")
    private String password;
  }

  @Data
  public static class LoginDto {
    @Email(message = "请使用注册邮箱登录")
    private String email;

    @NotBlank(message = "password must be a string")
    private String password;
  }

  @Data
  public static class ChangePasswordDto {
    @NotBlank(message = "oldPassword must be a string")
    private String oldPassword;

    @NotBlank(message = "newPassword must be a string")
    @Size(min = 8, message = "新密码至少 8 位")
    private String newPassword;
  }

  @PostMapping("/auth/email/code")
  public Map<String, Object> sendCode(@Valid @RequestBody SendEmailCodeDto dto) {
    return auth.sendEmailCode(dto.getEmail());
  }

  @PostMapping("/auth/register")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> register(@Valid @RequestBody RegisterDto dto) {
    return auth.register(Map.of(
        "nickname", nz(dto.getNickname()), "email", nz(dto.getEmail()),
        "phone", nz(dto.getPhone()), "code", nz(dto.getCode()), "password", nz(dto.getPassword())));
  }

  @PostMapping("/auth/login")
  public Map<String, Object> login(@Valid @RequestBody LoginDto dto) {
    return auth.login(dto.getEmail(), dto.getPassword());
  }

  @GetMapping("/auth/me")
  public Map<String, Object> me() {
    return auth.me(WebConfig.require().id());
  }

  @PutMapping("/auth/password")
  public Map<String, Object> changePassword(@Valid @RequestBody ChangePasswordDto dto) {
    return auth.changePassword(WebConfig.require().id(), dto.getOldPassword(), dto.getNewPassword());
  }

  private static String nz(String s) {
    return s == null ? "" : s;
  }
}
