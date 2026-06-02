package pk.ni.pasir_kacprzak_krzysztof.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import pk.ni.pasir_kacprzak_krzysztof.security.JwtUtil;

import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class JwtAuthFilter extends OncePerRequestFilter { // Filtr uruchamia się raz na każde żądanie [cite: 979, 1014]

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthFilter.class);

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;

    public JwtAuthFilter(JwtUtil jwtUtil, UserDetailsService userDetailsService) {
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // Odczytuje nagłówek "Authorization" z żądania [cite: 992, 1015]
        String authHeader = request.getHeader("Authorization");

        // Sprawdza, czy token istnieje i zaczyna się od "Bearer " [cite: 993, 1016]
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7); // Usuwa słowo "Bearer " z przodu [cite: 994, 1017]
            try {
                String email = jwtUtil.extractUsername(token); // Wyciąga e-mail z tokena [cite: 996, 1017]

                // Sprawdza, czy nie jesteśmy już przypadkiem zalogowani [cite: 997, 1018]
                if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                    UserDetails userDetails = userDetailsService.loadUserByUsername(email); // [cite: 998, 1019]

                    // Sprawdza ważność tokena [cite: 999, 1020]
                    if (jwtUtil.validateToken(token)) {
                        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                                userDetails, null, userDetails.getAuthorities());
                        // Ustawia użytkownika jako zalogowanego w Springu [cite: 1001-1003, 1021]
                        SecurityContextHolder.getContext().setAuthentication(authToken);
                    }
                }
            } catch (Exception ex) {
                logger.error("Błąd parsowania JWT: {}", ex.getMessage()); // [cite: 1004-1005]
            }
        }
        filterChain.doFilter(request, response); // Przekazuje żądanie dalej [cite: 1007]
    }
}