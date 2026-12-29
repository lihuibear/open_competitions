package cn.saiji.service;

import cn.saiji.config.GlobalExceptionHandler.ApiException;
import cn.saiji.entity.User;
import cn.saiji.entity.UserStatus;
import cn.saiji.repo.EmailBlocklistRepo;
import cn.saiji.repo.UserRepo;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

  private static final List<String> EMAIL_WHITELIST = List.of(
      "qq.com", "foxmail.com", "163.com", "126.com", "gmail.com", "outlook.com",
      "hotmail.com", "live.com", "sina.com", "sohu.com", "aliyun.com", "icloud.com");

  /** 邮箱验证码内存存储；多实例部署时迁移 Redis */
  private final Map<String, CodeEntry> emailCodes = new HashMap<>();
  /** 登录失败限流：同一邮箱 15 分钟内连续失败 5 次锁定 */
  private final Map<String, FailEntry> loginFails = new HashMap<>();

  private record CodeEntry(String code, long expiresAt, long sentAt) {}

  private static class FailEntry {
    int count;
    long firstAt;
  }

  private final UserRepo users;
  private final EmailBlocklistRepo blocklist;
  private final JwtService jwt;
  private final SystemService system;
  private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

  @org.springframework.beans.factory.annotation.Value("${saiji.prod:false}")
  private boolean prod;

  public AuthService(UserRepo users, EmailBlocklistRepo blocklist, JwtService jwt, SystemService system) {
    this.users = users;
    this.blocklist = blocklist;
    this.jwt = jwt;
    this.system = system;
  }

  /** 临时邮箱三层拦截：黑名单（库内）→ 白名单/edu → MX（接入 DoH 前放行） */
  public Map<String, Object> checkEmailDomain(String email) {
    String domain = email.contains("@") ? email.substring(email.indexOf('@') + 1).toLowerCase() : "";
    if (blocklist.findByDomain(domain).isPresent()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, domain + " 属于一次性邮箱域名，禁止注册");
    }
    boolean white = EMAIL_WHITELIST.stream().anyMatch(w -> domain.equals(w) || domain.endsWith("." + w))
        || domain.endsWith(".edu.cn");
    Map<String, Object> m = new HashMap<>();
    m.put("ok", true);
    m.put("layer", white ? "第 2 层 · 白名单" : "第 3 层 · MX 校验");
    m.put("message", white ? "主流邮箱域名，直接放行"
        : "非白名单域名 " + domain + "，MX 记录校验通过（开发期模拟）");
    return m;
  }

  public Map<String, Object> sendEmailCode(String email) {
    checkEmailDomain(email);
    if (users.findByEmail(email).isPresent()) {
      throw new ApiException(HttpStatus.CONFLICT, "该邮箱已注册，请直接登录");
    }
    CodeEntry prev = emailCodes.get(email);
    if (prev != null && System.currentTimeMillis() - prev.sentAt() < 60_000) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "发送过于频繁，请 60 秒后再试");
    }
    String code = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 1000000));
    emailCodes.put(email, new CodeEntry(code, System.currentTimeMillis() + 10 * 60_000, System.currentTimeMillis()));

    SystemService.Smtp cfg = system.smtp();
    if (cfg != null) {
      try {
        system.sendMail(cfg, email, "赛集 CompetitionHub 注册验证码",
            "你的注册验证码是 " + code + "，10 分钟内有效。若非本人操作请忽略本邮件。");
      } catch (Exception e) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "验证码邮件发送失败，请稍后重试");
      }
      return Map.of("message", "验证码已发送至邮箱（有效期 10 分钟）");
    }
    if (prod) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "邮件服务未配置（后台「系统→邮件设置」或 SMTP_ 环境变量），无法发送验证码");
    }
    // 开发环境：未配置 SMTP 时直接返回验证码便于联调
    return Map.of("message", "验证码已发送（开发模式：未配置 SMTP，直接返回）", "devCode", code);
  }

  private void verifyEmailCode(String email, String code) {
    CodeEntry entry = emailCodes.get(email);
    if (entry == null || System.currentTimeMillis() > entry.expiresAt()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "验证码已失效，请重新获取");
    }
    if (!entry.code().equals(code)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "验证码不正确");
    }
    emailCodes.remove(email);
  }

  public Map<String, Object> register(Map<String, String> dto) {
    String email = dto.get("email");
    checkEmailDomain(email);
    verifyEmailCode(email, dto.get("code"));

    if (users.findByEmail(email).isPresent()) {
      throw new ApiException(HttpStatus.CONFLICT, "该邮箱已注册");
    }
    if (users.findByPhone(dto.get("phone")).isPresent()) {
      throw new ApiException(HttpStatus.CONFLICT, "该手机号已被使用");
    }
    User u = new User();
    u.setNickname(dto.get("nickname"));
    u.setPhone(dto.get("phone"));
    u.setEmail(email);
    u.setPasswordHash(bcrypt.encode(dto.get("password")));
    u.setEmailVerified(true);
    u = users.save(u);
    system.bumpStat("registers");

    Map<String, Object> resp = new HashMap<>();
    resp.put("accessToken", jwt.sign(u.getId(), u.getNickname(), u.getRole().name()));
    resp.put("emailCheck", checkEmailDomain(email));
    resp.put("user", safeUser(u));
    return resp;
  }

  public Map<String, Object> login(String email, String password) {
    FailEntry fail = loginFails.get(email);
    if (fail != null && fail.count >= 5 && System.currentTimeMillis() - fail.firstAt < 15 * 60_000) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "登录失败次数过多，请 15 分钟后再试");
    }
    User u = users.findByEmail(email).orElse(null);
    if (u == null || !bcrypt.matches(password, u.getPasswordHash())) {
      if (fail != null && System.currentTimeMillis() - fail.firstAt < 15 * 60_000) {
        fail.count++;
      } else {
        FailEntry f = new FailEntry();
        f.count = 1;
        f.firstAt = System.currentTimeMillis();
        loginFails.put(email, f);
      }
      throw new ApiException(HttpStatus.UNAUTHORIZED, "邮箱或密码错误");
    }
    loginFails.remove(email);
    if (u.getStatus() == UserStatus.BANNED) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "账号已被封禁");
    }
    Map<String, Object> resp = new HashMap<>();
    resp.put("accessToken", jwt.sign(u.getId(), u.getNickname(), u.getRole().name()));
    resp.put("user", safeUser(u));
    return resp;
  }

  public Map<String, Object> me(int id) {
    User u = users.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "账号不存在"));
    return safeUser(u);
  }

  public Map<String, Object> changePassword(int id, String oldPassword, String newPassword) {
    User u = users.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "账号不存在"));
    if (!bcrypt.matches(oldPassword, u.getPasswordHash())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "原密码不正确");
    }
    if (bcrypt.matches(newPassword, u.getPasswordHash())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "新密码不能与原密码相同");
    }
    u.setPasswordHash(bcrypt.encode(newPassword));
    users.save(u);
    return Map.of("message", "密码已修改，下次登录请使用新密码");
  }

  public Map<String, Object> safeUser(User u) {
    Map<String, Object> m = new HashMap<>();
    m.put("id", u.getId());
    m.put("nickname", u.getNickname());
    m.put("phone", u.getPhone().substring(0, 3) + "****" + u.getPhone().substring(7));
    m.put("email", u.getEmail());
    m.put("role", u.getRole().name());
    m.put("status", u.getStatus().name());
    m.put("creditScore", u.getCreditScore());
    m.put("createdAt", u.getCreatedAt());
    return m;
  }
}
