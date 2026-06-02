package pk.ni.pasir_kacprzak_krzysztof.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AppConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(); // Zwraca narzędzie do szyfrowania BCrypt [cite: 618-620]
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}