package pk.ni.pasir_kacprzak_krzysztof.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice // Działa jak globalny strażnik błędów w całej aplikacji [cite: 406, 415]
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class) // Przechwytuje błędy walidacji z @Valid [cite: 409, 416]
    public ResponseEntity<Map<String, String>> handleValidationException(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();

        // Przechodzimy przez wszystkie błędy i pakujemy je do mapy: Pole -> Komunikat [cite: 412, 420-421]
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage())
        );

        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST); // Zwraca kod 400 Bad Request [cite: 414, 422]
    }
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleUserAlreadyExists(UserAlreadyExistsException ex) {
        Map<String, String> error = new HashMap<>();
        error.put("error", ex.getMessage());
        return new ResponseEntity<>(error, HttpStatus.CONFLICT); // Zwraca błąd 409 Conflict
    }
    @ExceptionHandler(jakarta.persistence.EntityNotFoundException.class)
    public org.springframework.http.ResponseEntity<java.util.Map<String, String>> handleEntityNotFound(jakarta.persistence.EntityNotFoundException ex) {
        java.util.Map<String, String> error = new java.util.HashMap<>();
        error.put("error", ex.getMessage());
        return new org.springframework.http.ResponseEntity<>(error, org.springframework.http.HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public org.springframework.http.ResponseEntity<java.util.Map<String, String>> handleAccessDenied(org.springframework.security.access.AccessDeniedException ex) {
        java.util.Map<String, String> error = new java.util.HashMap<>();
        error.put("error", ex.getMessage());
        return new org.springframework.http.ResponseEntity<>(error, org.springframework.http.HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(IllegalStateException.class)
    public org.springframework.http.ResponseEntity<java.util.Map<String, String>> handleIllegalState(IllegalStateException ex) {
        java.util.Map<String, String> error = new java.util.HashMap<>();
        error.put("error", ex.getMessage());
        return new org.springframework.http.ResponseEntity<>(error, org.springframework.http.HttpStatus.CONFLICT);
    }

    @ExceptionHandler({org.springframework.security.core.userdetails.UsernameNotFoundException.class, org.springframework.security.authentication.BadCredentialsException.class})
    public org.springframework.http.ResponseEntity<java.util.Map<String, String>> handleAuthentication(RuntimeException ex) {
        java.util.Map<String, String> error = new java.util.HashMap<>();
        error.put("error", ex.getMessage());
        return new org.springframework.http.ResponseEntity<>(error, org.springframework.http.HttpStatus.UNAUTHORIZED);
    }
}