package cn.saiji.config;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.context.annotation.Bean;

/** 开发环境放行全部来源，生产环境使用 CORS_ORIGIN 白名单。 */
@Configuration
public class WebConfig {

  @Value("${saiji.cors-origin:}")
  private String corsOrigin;

  @Value("${saiji.prod:false}")
  private boolean prod;

  /** 必须排在 AuthFilter 之前，否则预检 OPTIONS 会先被 401 */
  @Bean
  public FilterRegistrationBean<CorsFilter> corsFilter() {
    CorsConfiguration cfg = new CorsConfiguration();
    if (corsOrigin != null && !corsOrigin.isBlank()) {
      for (String o : corsOrigin.split(",")) cfg.addAllowedOriginPattern(o.trim());
    } else if (prod) {
      // 生产未配置白名单：反代后 Host 是 127.0.0.1，同站请求也会被判跨域而 403，
      // 因此生产必须配置 saiji.cors-origin
    } else {
      cfg.addAllowedOriginPattern("*");
    }
    cfg.addAllowedMethod("*");
    cfg.addAllowedHeader("*");
    UrlBasedCorsConfigurationSource src = new UrlBasedCorsConfigurationSource();
    src.registerCorsConfiguration("/**", cfg);
    FilterRegistrationBean<CorsFilter> reg = new FilterRegistrationBean<>(new CorsFilter(src));
    reg.setOrder(Ordered.HIGHEST_PRECEDENCE);
    return reg;
  }

  /** 从请求属性里取当前登录用户（由 AuthFilter 放入） */
  public static AuthFilter.Principal current() {
    ServletRequestAttributes attrs =
        (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
    if (attrs == null) return null;
    return (AuthFilter.Principal) attrs.getRequest().getAttribute("principal");
  }

  public static AuthFilter.Principal require() {
    AuthFilter.Principal p = current();
    if (p == null) throw new GlobalExceptionHandler.ApiException(
        org.springframework.http.HttpStatus.UNAUTHORIZED, "未登录");
    return p;
  }
}
