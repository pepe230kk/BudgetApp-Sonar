package pk.ni.pasir_kacprzak_krzysztof.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class WebSecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public WebSecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter; // [cite: 1033-1035]
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .cors(Customizer.withDefaults()) // [cite: 1040, 1051]
                .csrf(AbstractHttpConfigurer::disable) // Wyłącza domyślne formularze (robimy REST API) [cite: 1041, 1052-1053]
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll() // Pozwala na dostęp do logowania bez tokena [cite: 1043, 1060-1061]
                        .requestMatchers("/api/auth/**", "/graphql", "/ws/group-notifications/**", "/ws/stomp-dummy/**").permitAll() // Wszystko inne WYMAGA ZALOGOWANIA (tokena) [cite: 1044, 1064-1065]
                )
                // Wyłącza sesje w pamięci serwera, każda prośba musi mieć token (tzw. bezstanowość) [cite: 1045-1047, 1066]
                .sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Dodaje naszego "ochroniarza" przed głównym sprawdzaniem Springa [cite: 1048, 1057-1059]
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}