package pk.ni.pasir_kacprzak_krzysztof.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pk.ni.pasir_kacprzak_krzysztof.model.User;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email); // Szukanie użytkownika po emailu [cite: 607]
}