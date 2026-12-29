package cn.saiji;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SaijiApplication {

  public static void main(String[] args) {
    // 将宝塔部署使用的 mysql://user:pass@host:port/db 转换为 JDBC URL
    String du = System.getenv("DATABASE_URL");
    if (du != null) {
      Matcher m = Pattern.compile("mysql://([^:]+):([^@]+)@([^:/]+):(\\d+)/([^?]+)").matcher(du);
      if (m.find()) {
        System.setProperty("DATABASE_URL_JDBC",
            "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8"
                .formatted(m.group(3), m.group(4), m.group(5)));
        System.setProperty("DB_USER", m.group(1));
        System.setProperty("DB_PASS", m.group(2));
      }
    }
    // 兼容已上线的 Java 部署，避免升级后意外进入开发模式。
    if ("production".equals(System.getenv("NODE_ENV"))) {
      System.setProperty("saiji.prod", "true");
    }
    SpringApplication.run(SaijiApplication.class, args);
  }
}
