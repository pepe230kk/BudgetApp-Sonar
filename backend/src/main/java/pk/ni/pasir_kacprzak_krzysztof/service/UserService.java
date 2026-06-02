package pk.ni.pasir_kacprzak_krzysztof.service;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pk.ni.pasir_kacprzak_krzysztof.dto.LoginDto;
import pk.ni.pasir_kacprzak_krzysztof.dto.UserDTO;
import pk.ni.pasir_kacprzak_krzysztof.exception.UserAlreadyExistsException;
import pk.ni.pasir_kacprzak_krzysztof.model.User;
import pk.ni.pasir_kacprzak_krzysztof.repository.UserRepository;
import pk.ni.pasir_kacprzak_krzysztof.security.JwtUtil;

import java.util.ArrayList;

@Service
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;

    // Spring automatycznie wstrzykuje wymagane narzędzia [cite: 683-688, 704]
    public UserService(UserRepository userRepository, PasswordEncoder encoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.encoder = encoder;
        this.jwtUtil = jwtUtil;
    }

    // 1. REJESTRACJA [cite: 731-740]
    public User register(UserDTO dto) {
        // Sprawdzamy, czy email jest zajęty [cite: 732-734]
        if (userRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new UserAlreadyExistsException("Użytkownik z tym adresem e-mail już istnieje");
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        user.setPassword(encoder.encode(dto.getPassword())); // Szyfrujemy hasło! [cite: 706, 739]
        return userRepository.save(user);
    }

    // 2. LOGOWANIE [cite: 696-703, 708-713]
    public String login(LoginDto dto) {
        User user = userRepository.findByEmail(dto.getEmail())
                .orElseThrow(() -> new UsernameNotFoundException("Nie znaleziono użytkownika"));

        // Sprawdzamy, czy hasło z formularza pasuje do tego z bazy [cite: 699-701, 712]
        if (!encoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Nieprawidłowe dane logowania");
        }

        // Zwracamy wygenerowany token JWT [cite: 702, 713]
        return jwtUtil.generateToken(user);
    }

    // 3. WYSZUKIWANIE ZALOGOWANEGO UŻYTKOWNIKA (Potrzebne Springowi do zabezpieczeń) [cite: 1091-1100]
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Nie znaleziono użytkownika: " + email));

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                new ArrayList<>() // Na razie pusta lista uprawnień/ról
        );
    }
}
