package pk.ni.pasir_kacprzak_krzysztof.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import pk.ni.pasir_kacprzak_krzysztof.dto.LoginDto;
import pk.ni.pasir_kacprzak_krzysztof.dto.UserDTO;
import pk.ni.pasir_kacprzak_krzysztof.service.UserService;

@RestController
@RequestMapping("/api/auth") // To jest główny adres dla tego kontrolera [cite: 760-761]
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService; // [cite: 763-764]
    }

    // Endpoint do rejestracji: http://localhost:8080/api/auth/register [cite: 765]
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody UserDTO userDTO) {
        return ResponseEntity.ok(userService.register(userDTO)); // [cite: 766-768]
    }

    // Endpoint do logowania: http://localhost:8080/api/auth/login [cite: 769]
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginDto dto) {
        try {
            String token = userService.login(dto); // [cite: 771-772]
            // Zwracamy token w formacie JSON np. {"token": "eyJhbGciOiJIUzUxMiJ9..."} [cite: 773]
            return ResponseEntity.ok(Map.of("token", token));
        } catch (UsernameNotFoundException | BadCredentialsException e) {
            // Jeśli ktoś poda złe hasło lub email, zwracamy błąd 401 Unauthorized [cite: 774-775]
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
        }
    }
}