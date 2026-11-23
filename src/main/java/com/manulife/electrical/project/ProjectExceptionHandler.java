package com.manulife.electrical.project;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ProjectExceptionHandler {

    @ExceptionHandler(ProjectNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(ProjectNotFoundException ex) { return response(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", ex.getMessage()); }

    @ExceptionHandler(DuplicateProjectCodeException.class)
    public ResponseEntity<Map<String, Object>> duplicate(DuplicateProjectCodeException ex) { return response(HttpStatus.CONFLICT, "PROJECT_CODE_CONFLICT", ex.getMessage()); }

    @ExceptionHandler(ProjectVersionConflictException.class)
    public ResponseEntity<Map<String, Object>> versionConflict(ProjectVersionConflictException ex) { return response(HttpStatus.CONFLICT, "PROJECT_VERSION_CONFLICT", ex.getMessage()); }

    private ResponseEntity<Map<String, Object>> response(HttpStatus status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code); body.put("message", message);
        String correlationId = MDC.get("correlationId");
        if (correlationId != null && !correlationId.isBlank()) body.put("correlationId", correlationId);
        return ResponseEntity.status(status).body(body);
    }
}
