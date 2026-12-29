package cn.saiji.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 公共小工具：日期格式化 / JSON */
public final class AppUtil {
  public static final ObjectMapper MAPPER = new ObjectMapper();
  public static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy-MM-dd");
  public static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

  private AppUtil() {}

  public static String d(LocalDateTime t) {
    return t == null ? null : t.format(D);
  }

  public static String dt(LocalDateTime t) {
    return t == null ? null : t.format(DT);
  }

  public static JsonNode json(String s) {
    if (s == null || s.isBlank()) return null;
    try {
      return MAPPER.readTree(s);
    } catch (Exception e) {
      return null;
    }
  }

  public static String jsonString(Object o) {
    if (o == null) return null;
    if (o instanceof String s) return s;
    try {
      return MAPPER.writeValueAsString(o);
    } catch (Exception e) {
      return String.valueOf(o);
    }
  }
}
