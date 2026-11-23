package com.manulife.electrical.design;

import org.slf4j.MDC; import org.springframework.core.Ordered; import org.springframework.core.annotation.Order; import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestControllerAdvice @Order(Ordered.HIGHEST_PRECEDENCE)
public class DesignExceptionHandler {
    @ExceptionHandler(DesignWorkflowException.class) public ResponseEntity<Map<String,Object>> workflow(DesignWorkflowException ex) { return response(HttpStatus.CONFLICT,"DESIGN_WORKFLOW_CONFLICT",ex.getMessage()); }
    @ExceptionHandler(DesignNotFoundException.class) public ResponseEntity<Map<String,Object>> notFound(DesignNotFoundException ex) { return response(HttpStatus.NOT_FOUND,"DESIGN_NOT_FOUND",ex.getMessage()); }
    @ExceptionHandler(SnapshotIntegrityException.class) public ResponseEntity<Map<String,Object>> integrity(SnapshotIntegrityException ex) { return response(HttpStatus.CONFLICT,"SNAPSHOT_INTEGRITY_ERROR",ex.getMessage()); }
    @ExceptionHandler(ProjectArchivedException.class) public ResponseEntity<Map<String,Object>> archived(ProjectArchivedException ex) { return response(HttpStatus.CONFLICT,"PROJECT_ARCHIVED",ex.getMessage()); }
    private ResponseEntity<Map<String,Object>> response(HttpStatus status,String code,String message) { Map<String,Object> body=new LinkedHashMap<>(); body.put("code",code); body.put("message",message); String id=MDC.get("correlationId"); if(id!=null&&!id.isBlank())body.put("correlationId",id); return ResponseEntity.status(status).body(body); }
}
