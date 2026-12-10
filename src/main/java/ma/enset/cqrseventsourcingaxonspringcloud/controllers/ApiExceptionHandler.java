package ma.enset.cqrseventsourcingaxonspringcloud.controllers;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.axonframework.commandhandling.CommandExecutionException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String,String>> validation(MethodArgumentNotValidException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", "Invalid request", "detail",
                exception.getBindingResult().getFieldErrors().stream().map(e -> e.getField()+": "+e.getDefaultMessage())
                        .findFirst().orElse("Validation failed")));
    }

    @ExceptionHandler(java.util.NoSuchElementException.class)
    ResponseEntity<Map<String,String>> missing(java.util.NoSuchElementException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "error", "Not found", "detail", exception.getMessage()));
    }

    @ExceptionHandler({ IllegalArgumentException.class, IllegalStateException.class, CommandExecutionException.class })
    ResponseEntity<Map<String,String>> business(Exception exception) {
        Throwable cause = exception instanceof CommandExecutionException && exception.getCause()!=null
                ? exception.getCause() : exception;
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "error", "Business rule rejected", "detail", cause.getMessage()==null?"Command rejected":cause.getMessage()));
    }
}
