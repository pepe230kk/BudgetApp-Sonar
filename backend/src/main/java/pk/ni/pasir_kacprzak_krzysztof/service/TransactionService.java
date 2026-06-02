package pk.ni.pasir_kacprzak_krzysztof.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import pk.ni.pasir_kacprzak_krzysztof.dto.TransactionDTO;
import pk.ni.pasir_kacprzak_krzysztof.model.Transaction;
import pk.ni.pasir_kacprzak_krzysztof.model.TransactionType;
import pk.ni.pasir_kacprzak_krzysztof.model.User;
import pk.ni.pasir_kacprzak_krzysztof.repository.TransactionRepository;
import pk.ni.pasir_kacprzak_krzysztof.repository.UserRepository;
import pk.ni.pasir_kacprzak_krzysztof.dto.BalanceDTO;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    // Dodaliśmy UserRepository do konstruktora [cite: 891-897]
    public TransactionService(TransactionRepository transactionRepository, UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    // Metoda wyciągająca zalogowanego użytkownika z "kontekstu" Springa
    public User getCurrentUser() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new AccessDeniedException("Użytkownik nie jest uwierzytelniony");
        }
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("Nie znaleziono zalogowanego użytkownika: " + email));
    }

    // Pobiera TYLKO transakcje zalogowanego użytkownika [cite: 907-914]
    public List<Transaction> getAllTransactions() {
        User user = getCurrentUser();
        return transactionRepository.findAllByUser(user);
    }

    // Pobiera konkretną transakcję, ale sprawdza, czy należy do Ciebie [cite: 927]
    public Transaction getTransactionById(Long id) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Nie znaleziono transakcji o ID " + id));

        if (!transaction.getUser().getEmail().equals(getCurrentUser().getEmail())) {
            throw new AccessDeniedException("Nie masz dostępu do tej transakcji");
        }
        return transaction;
    }

    // Tworzy transakcję i od razu przypisuje ją do Ciebie [cite: 928-936]
    public Transaction createTransaction(TransactionDTO transactionDTO) {
        Transaction transaction = new Transaction();
        transaction.setAmount(transactionDTO.getAmount());
        transaction.setType(TransactionType.valueOf(transactionDTO.getType()));
        transaction.setTags(transactionDTO.getTags());
        transaction.setNotes(transactionDTO.getNotes());
        transaction.setUser(getCurrentUser()); // Przypisanie właściciela!
        transaction.setTimestamp(java.time.LocalDateTime.now()); // DODANA LINIJKA
        return transactionRepository.save(transaction);
    }

    // Aktualizuje transakcję (najpierw sprawdza własność) [cite: 938-949]
    public Transaction updateTransaction(Long id, TransactionDTO transactionDTO) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Nie znaleziono transakcji o ID " + id));

        if (!transaction.getUser().getEmail().equals(getCurrentUser().getEmail())) {
            throw new AccessDeniedException("Nie masz dostępu do tej transakcji");
        }

        transaction.setAmount(transactionDTO.getAmount());
        transaction.setType(TransactionType.valueOf(transactionDTO.getType()));
        transaction.setTags(transactionDTO.getTags());
        transaction.setNotes(transactionDTO.getNotes());

        return transactionRepository.save(transaction);
    }

    // Usuwa transakcję (sprawdza własność) [cite: 927]
    public void deleteTransaction(Long id) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Nie znaleziono transakcji o ID " + id));

        if (!transaction.getUser().getEmail().equals(getCurrentUser().getEmail())) {
            throw new AccessDeniedException("Nie masz dostępu do tej transakcji");
        }
        transactionRepository.delete(transaction);
    }
    // Zmieniona metoda: dodano argument 'Float days'
    public BalanceDTO getUserBalance(User user, Float days) {
        List<Transaction> userTransactions;

        // Jeśli podano dni, obliczamy datę graniczną i filtrujemy
        if (days != null && days > 0) {
            long secondsToSubtract = (long) (days * 24 * 60 * 60);
            java.time.LocalDateTime cutoff = java.time.LocalDateTime.now().minusSeconds(secondsToSubtract);
            userTransactions = transactionRepository.findAllByUserAndTimestampGreaterThanEqual(user, cutoff);
        } else {
            // Jeśli nie podano dni, bierzemy wszystko jak wcześniej
            userTransactions = transactionRepository.findAllByUser(user);
        }

        double income = userTransactions.stream()
                .filter(t -> t.getType() == TransactionType.INCOME)
                .mapToDouble(Transaction::getAmount)
                .sum();

        double expense = userTransactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .mapToDouble(Transaction::getAmount)
                .sum();

        return new BalanceDTO(income, expense, income - expense);
    }
}