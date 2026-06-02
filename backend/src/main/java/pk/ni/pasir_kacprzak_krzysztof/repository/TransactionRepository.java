package pk.ni.pasir_kacprzak_krzysztof.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pk.ni.pasir_kacprzak_krzysztof.model.Transaction;
import pk.ni.pasir_kacprzak_krzysztof.model.User;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // TA METODA ROZWIĄŻE DRUGI BŁĄD:
    List<Transaction> findAllByUser(User user);
    List<Transaction> findAllByUserAndTimestampGreaterThanEqual(User user, java.time.LocalDateTime timestamp);
}
