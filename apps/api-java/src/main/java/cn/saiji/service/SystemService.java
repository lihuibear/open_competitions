package cn.saiji.service;

import cn.saiji.entity.DailyStat;
import cn.saiji.repo.DailyStatRepo;
import cn.saiji.repo.SystemConfigRepo;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/** 系统配置：键值存库（SMTP 邮件设置等）；平台日统计 */
@Service
public class SystemService {

  private final SystemConfigRepo configs;
  private final DailyStatRepo stats;

  public SystemService(SystemConfigRepo configs, DailyStatRepo stats) {
    this.configs = configs;
    this.stats = stats;
  }

  public String get(String key) {
    return configs.findByKey(key).map(cn.saiji.entity.SystemConfig::getValue).orElse(null);
  }

  public void set(String key, String value) {
    cn.saiji.entity.SystemConfig c = configs.findByKey(key).orElseGet(() -> {
      cn.saiji.entity.SystemConfig n = new cn.saiji.entity.SystemConfig();
      n.setKey(key);
      return n;
    });
    c.setValue(value);
    c.setUpdatedAt(LocalDateTime.now());
    configs.save(c);
  }

  public record Smtp(String host, int port, String user, String pass, String from) {}

  /** SMTP 配置：数据库优先，回落环境变量；未配置返回 null */
  public Smtp smtp() {
    String host = orEnv(get("smtp.host"), "SMTP_HOST");
    String user = orEnv(get("smtp.user"), "SMTP_USER");
    String pass = orEnv(get("smtp.pass"), "SMTP_PASS");
    if (host == null || host.isBlank() || user == null || user.isBlank() || pass == null || pass.isBlank()) {
      return null;
    }
    int port;
    try {
      port = Integer.parseInt(orEnv(get("smtp.port"), "SMTP_PORT"));
    } catch (Exception e) {
      port = 465;
    }
    String from = orEnv(get("smtp.from"), "SMTP_FROM");
    return new Smtp(host, port, user, pass, from == null || from.isBlank() ? user : from);
  }

  private String orEnv(String dbVal, String envKey) {
    if (dbVal != null && !dbVal.isBlank()) return dbVal;
    String v = System.getenv(envKey);
    return v == null || v.isBlank() ? null : v;
  }

  public Map<String, Object> smtpForAdmin() {
    Smtp cfg = smtp();
    if (cfg == null) return Map.of("configured", false);
    Map<String, Object> m = new HashMap<>();
    m.put("configured", true);
    m.put("host", cfg.host());
    m.put("port", cfg.port());
    m.put("user", cfg.user());
    m.put("from", cfg.from());
    m.put("hasPass", true);
    return m;
  }

  public Map<String, Object> saveSmtp(Map<String, Object> input) {
    set("smtp.host", str(input.get("host")));
    Object portObj = input.get("port");
    int port = 465;
    if (portObj instanceof Number n) port = n.intValue();
    else if (portObj instanceof String s && !s.isBlank()) {
      try {
        port = Integer.parseInt(s);
      } catch (Exception ignored) {
      }
    }
    set("smtp.port", String.valueOf(port));
    set("smtp.user", str(input.get("user")));
    String pass = str(input.get("pass"));
    if (pass != null && !pass.isBlank()) set("smtp.pass", pass);
    if (input.containsKey("from")) {
      set("smtp.from", str(input.get("from")));
    }
    return smtpForAdmin();
  }

  private String str(Object o) {
    return o == null ? null : String.valueOf(o);
  }

  public void sendMail(Smtp cfg, String to, String subject, String text) throws Exception {
    JavaMailSenderImpl sender = new JavaMailSenderImpl();
    sender.setHost(cfg.host());
    sender.setPort(cfg.port());
    sender.setUsername(cfg.user());
    sender.setPassword(cfg.pass());
    Properties props = sender.getJavaMailProperties();
    props.put("mail.transport.protocol", "smtp");
    props.put("mail.smtp.auth", "true");
    props.put("mail.smtp.connectiontimeout", "10000");
    props.put("mail.smtp.timeout", "15000");
    if (cfg.port() == 465) {
      props.put("mail.smtp.ssl.enable", "true");
    } else {
      props.put("mail.smtp.starttls.enable", "true");
    }
    MimeMessage msg = sender.createMimeMessage();
    MimeMessageHelper helper = new MimeMessageHelper(msg, false, "UTF-8");
    helper.setFrom(parseFrom(cfg));
    helper.setTo(to);
    helper.setSubject(subject);
    helper.setText(text);
    sender.send(msg);
  }

  private InternetAddress parseFrom(Smtp cfg) throws Exception {
    String from = cfg.from();
    int lt = from.indexOf('<');
    if (lt >= 0 && from.trim().endsWith(">")) {
      String name = from.substring(0, lt).trim();
      String addr = from.substring(lt + 1, from.length() - 1).trim();
      return new InternetAddress(addr, name, "UTF-8");
    }
    return new InternetAddress(from);
  }

  /** 平台日统计：按天累加 */
  public void bumpStat(String field) {
    try {
      String date = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
      DailyStat row = stats.findById(date).orElseGet(() -> {
        DailyStat n = new DailyStat();
        n.setDate(date);
        n.setVisits(0);
        n.setRegisters(0);
        return n;
      });
      if ("visits".equals(field)) row.setVisits(row.getVisits() + 1);
      else row.setRegisters(row.getRegisters() + 1);
      stats.save(row);
    } catch (Exception ignored) {
    }
  }

  /** 最近 N 天序列（缺数据的日期补 0），date 字段为 MM-dd */
  public List<Map<String, Object>> dailyStats(int days) {
    LocalDate start = LocalDate.now().minusDays(days - 1);
    Map<String, DailyStat> byDate = new HashMap<>();
    for (DailyStat s : stats.findAll()) {
      byDate.put(s.getDate(), s);
    }
    List<Map<String, Object>> series = new ArrayList<>();
    for (int i = 0; i < days; i++) {
      LocalDate d = start.plusDays(i);
      String key = d.format(DateTimeFormatter.ISO_LOCAL_DATE);
      DailyStat row = byDate.get(key);
      Map<String, Object> m = new HashMap<>();
      m.put("date", key.substring(5));
      m.put("visits", row == null ? 0 : row.getVisits());
      m.put("registers", row == null ? 0 : row.getRegisters());
      series.add(m);
    }
    return series;
  }
}
