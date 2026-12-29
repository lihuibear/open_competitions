package cn.saiji.config;

import cn.saiji.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

/**
 * 全局认证和角色校验。
 * - 公开路由无需登录；其余必须携带 Bearer Token
 * - /admin/**、公告管理、新增竞赛需要 ADMIN 角色
 */
@Component
public class AuthFilter extends OncePerRequestFilter {

  private final JwtService jwt;
  private final ObjectMapperWriter writer;

  public AuthFilter(JwtService jwt, ObjectMapperWriter writer) {
    this.jwt = jwt;
    this.writer = writer;
  }

  public record Principal(Integer id, String nickname, String role) {}

  /** path 以 /** 结尾表示前缀匹配 */
  private record RouteRule(String method, String path) {}

  private static final List<RouteRule> PUBLIC = List.of(
      new RouteRule("POST", "/auth/email/code"),
      new RouteRule("POST", "/auth/register"),
      new RouteRule("POST", "/auth/login"),
      new RouteRule("GET", "/competitions/**"),
      new RouteRule("GET", "/categories"),
      new RouteRule("GET", "/announcements/latest")
  );

  private static final List<RouteRule> ADMIN = List.of(
      new RouteRule(null, "/admin/**"),
      new RouteRule("POST", "/competitions"),
      new RouteRule("GET", "/announcements/list"),
      new RouteRule("POST", "/announcements"),
      new RouteRule("DELETE", "/announcements/**")
  );

  private boolean matches(List<RouteRule> rules, String method, String path) {
    for (RouteRule r : rules) {
      if (r.method() != null && !r.method().equals(method)) continue;
      boolean hit = r.path().endsWith("/**")
          ? path.startsWith(r.path().substring(0, r.path().length() - 3))
          : path.equals(r.path());
      if (hit) return true;
    }
    return false;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    String path = new UrlPathHelper().getPathWithinApplication(req);
    if (path == null) {
      chain.doFilter(req, res);
      return;
    }
    if (matches(PUBLIC, req.getMethod(), path)) {
      chain.doFilter(req, res);
      return;
    }
    String auth = req.getHeader("Authorization");
    String token = auth == null ? "" : auth.replaceFirst("(?i)^Bearer\\s+", "");
    if (token.isBlank()) {
      writer.write(res, 401, "未登录");
      return;
    }
    Claims claims;
    try {
      claims = jwt.parse(token);
    } catch (Exception e) {
      writer.write(res, 401, "登录已过期，请重新登录");
      return;
    }
    Object sub = claims.get("sub");
    int uid = sub instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(sub));
    Principal p = new Principal(uid, (String) claims.get("nickname"), (String) claims.get("role"));
    if (matches(ADMIN, req.getMethod(), path) && !"ADMIN".equals(p.role())) {
      writer.write(res, 403, "需要管理员权限");
      return;
    }
    req.setAttribute("principal", p);
    chain.doFilter(req, res);
  }
}
