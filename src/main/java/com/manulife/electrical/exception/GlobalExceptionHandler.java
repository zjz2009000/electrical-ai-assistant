package com.manulife.electrical.exception;

import com.manulife.electrical.service.RequirementProviderException;
import com.manulife.electrical.service.RequirementProviderUnavailableException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().body(error("VALIDATION_ERROR", "请求参数校验失败。"));
    }

    @ExceptionHandler({IllegalArgumentException.class, MissingServletRequestParameterException.class, MissingServletRequestPartException.class})
    public ResponseEntity<Map<String, Object>> badRequest(Exception ex) {
        return ResponseEntity.badRequest().body(error("BAD_REQUEST", ex.getMessage()));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> unsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(error("UNSUPPORTED_MEDIA_TYPE", "请求Content-Type不受支持：" + ex.getContentType()));
    }

    @ExceptionHandler(RequirementProviderUnavailableException.class)
    public ResponseEntity<Map<String, Object>> aiProviderUnavailable(RequirementProviderUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error("AI_PROVIDER_UNAVAILABLE", ex.getMessage()));
    }

    @ExceptionHandler(RequirementProviderException.class)
    public ResponseEntity<Map<String, Object>> aiProviderError(RequirementProviderException ex) {
        Throwable cause = ex;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }

        if (cause instanceof UnrecognizedPropertyException jsonEx) {
            log.warn(
                    "AI JSON validation failed: unknownField={}, targetType={}",
                    jsonEx.getPropertyName(),
                    jsonEx.getReferringClass() == null
                            ? "unknown"
                            : jsonEx.getReferringClass().getSimpleName()
            );
        } else {
            log.warn(
                    "AI provider request failed: type={}, rootCauseType={}",
                    ex.getClass().getSimpleName(),
                    cause.getClass().getSimpleName()
            );
        }
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error("AI_PROVIDER_ERROR", "AI Provider调用失败，请稍后重试或使用RULE模式。"));
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> unexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error("INTERNAL_ERROR", "系统处理失败，请查看服务端日志"));
    }

    private Map<String, Object> error(String code, String message) {
        return Map.of("code", code, "message", message == null ? "请求处理失败" : message);
    }
}
