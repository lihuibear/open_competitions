package cn.saiji.config;

import cn.saiji.util.AppUtil;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

/** 统一输出错误响应 {message, statusCode} */
@Component
public class ObjectMapperWriter {

  public void write(HttpServletResponse res, int status, Object message) throws IOException {
    res.setStatus(status);
    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
    res.setCharacterEncoding(StandardCharsets.UTF_8.name());
    AppUtil.MAPPER.writeValue(res.getWriter(), Map.of("message", message, "statusCode", status));
  }
}
