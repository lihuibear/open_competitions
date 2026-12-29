package cn.saiji.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

  private final SecretKey key;
  private final Duration expire;

  public JwtService(@Value("${saiji.jwt-secret}") String secret,
      @Value("${saiji.jwt-expire-days:7}") int days,
      @Value("${saiji.prod:false}") boolean prod) throws Exception {
    if (prod && (secret.isBlank() || "dev-secret".equals(secret) || "dev-secret-change-me".equals(secret))) {
      throw new IllegalStateException("生产环境必须设置强随机的 JWT_SECRET（见 .env.example）");
    }
    // 任意长度的密钥经 SHA-256 派生为 32 字节，满足 HMAC-SHA256 的最低长度要求
    this.key = Keys.hmacShaKeyFor(
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(secret.getBytes(StandardCharsets.UTF_8)));
    this.expire = Duration.ofDays(days);
  }

  public String sign(int sub, String nickname, String role) {
    Date now = new Date();
    return Jwts.builder()
        .claim("sub", String.valueOf(sub))
        .claim("nickname", nickname)
        .claim("role", role)
        .issuedAt(now)
        .expiration(new Date(now.getTime() + expire.toMillis()))
        .signWith(key)
        .compact();
  }

  public Claims parse(String token) {
    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
  }
}
