package pk.ni.pasir_kacprzak_krzysztof.controller;

import jakarta.validation.Valid;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import pk.ni.pasir_kacprzak_krzysztof.dto.BalanceDTO; // Dodany import!
import pk.ni.pasir_kacprzak_krzysztof.dto.TransactionDTO;
import pk.ni.pasir_kacprzak_krzysztof.model.Transaction;
import pk.ni.pasir_kacprzak_krzysztof.model.User; // Dodany import!
import pk.ni.pasir_kacprzak_krzysztof.service.TransactionService;

import java.util.List;

@Controller
public class TransactionGraphQLController {

    private final TransactionService transactionService;

    public TransactionGraphQLController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @QueryMapping
    public List<Transaction> transactions() {
        return transactionService.getAllTransactions();
    }

    @QueryMapping
    public BalanceDTO userBalance(@Argument Float days) {
        User user = transactionService.getCurrentUser();
        return transactionService.getUserBalance(user, days); // Przekazujemy dni do kalkulatora
    }

    // Metoda do dodawania transakcji [cite: 318]
    @MutationMapping
    public Transaction addTransaction(@Valid @Argument TransactionDTO transactionDTO) {
        return transactionService.createTransaction(transactionDTO);
    }

    // Metoda do edycji transakcji [cite: 318]
    @MutationMapping
    public Transaction updateTransaction(@Argument Long id, @Valid @Argument TransactionDTO transactionDTO) {
        return transactionService.updateTransaction(id, transactionDTO);
    }

    // Zadanie samodzielne: Metoda do usuwania transakcji [cite: 322]
    @MutationMapping
    public Boolean deleteTransaction(@Argument Long id) {
        transactionService.deleteTransaction(id);
        return true;
    }
}