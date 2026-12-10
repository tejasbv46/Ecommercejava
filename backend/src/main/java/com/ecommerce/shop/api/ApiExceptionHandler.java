package com.ecommerce.shop.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log=LoggerFactory.getLogger(ApiExceptionHandler.class);
    public record ErrorBody(Instant timestamp,int status,String error,String message,String path,Map<String,String> fields) { }
    @ExceptionHandler(ResponseStatusException.class) ResponseEntity<ErrorBody> status(ResponseStatusException ex,HttpServletRequest req){HttpStatusCode code=ex.getStatusCode();return ResponseEntity.status(code).body(body(code,ex.getReason()==null?"Request failed":ex.getReason(),req,Map.of()));}
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ErrorBody> validation(MethodArgumentNotValidException ex,HttpServletRequest req){Map<String,String> fields=new TreeMap<>();for(FieldError e:ex.getBindingResult().getFieldErrors())fields.putIfAbsent(e.getField(),e.getDefaultMessage());return ResponseEntity.badRequest().body(body(HttpStatus.BAD_REQUEST,"Check the highlighted fields",req,fields));}
    @ExceptionHandler(ConstraintViolationException.class) ResponseEntity<ErrorBody> constraint(ConstraintViolationException ex,HttpServletRequest req){return ResponseEntity.badRequest().body(body(HttpStatus.BAD_REQUEST,ex.getMessage(),req,Map.of()));}
    @ExceptionHandler(HttpMessageNotReadableException.class) ResponseEntity<ErrorBody> unreadable(HttpMessageNotReadableException ex,HttpServletRequest req){return ResponseEntity.badRequest().body(body(HttpStatus.BAD_REQUEST,"Request body is missing or invalid",req,Map.of()));}
    @ExceptionHandler(Exception.class) ResponseEntity<ErrorBody> unexpected(Exception ex,HttpServletRequest req){log.error("Unhandled API error for {} {}",req.getMethod(),req.getRequestURI(),ex);return ResponseEntity.internalServerError().body(body(HttpStatus.INTERNAL_SERVER_ERROR,"The request could not be completed",req,Map.of()));}
    private ErrorBody body(HttpStatusCode status,String message,HttpServletRequest req,Map<String,String> fields){return new ErrorBody(Instant.now(),status.value(),HttpStatus.valueOf(status.value()).getReasonPhrase(),message,req.getRequestURI(),fields);}
}
