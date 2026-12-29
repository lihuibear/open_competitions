package cn.saiji.config;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 统一错误响应 {message, statusCode}，校验失败时 message 为字符串数组 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<?> api(ApiException e) {
    return ResponseEntity.status(e.getStatus()).body(java.util.Map.of(
        "message", e.getMessage() == null ? "" : e.getMessage(),
        "statusCode", e.getStatus().value()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<?> valid(MethodArgumentNotValidException e) {
    List<String> msgs = e.getBindingResult().getFieldErrors().stream()
        .map(f -> f.getDefaultMessage() == null ? "字段校验失败" : f.getDefaultMessage())
        .toList();
    return ResponseEntity.badRequest().body(java.util.Map.of(
        "message", msgs, "statusCode", 400));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<?> other(Exception e) {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
        "message", e.getMessage() == null ? "服务器内部错误" : e.getMessage(),
        "statusCode", 500));
  }

  /** 业务异常：携带 HTTP 状态码 */
  public static class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
      super(message);
      this.status = status;
    }

    public HttpStatus getStatus() {
      return status;
    }
  }
}
