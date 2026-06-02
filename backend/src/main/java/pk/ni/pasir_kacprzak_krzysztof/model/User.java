package pk.ni.pasir_kacprzak_krzysztof.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity // Informuje Springa, że to klasa mapowana na tabelę w bazie [cite: 549, 561]
@Table(name = "users") // Ustawiamy nazwę tabeli na "users" [cite: 549, 562-563]
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Nazwa użytkownika jest wymagana")
    private String username;

    @Email(message = "Podaj poprawny adres e-mail")
    @NotBlank(message = "Adres e-mail jest wymagany")
    @Column(nullable = false, unique = true) // Chroni dane i blokuje duplikaty [cite: 557, 570-573]
    private String email;

    @NotBlank(message = "Hasło nie może być puste")
    private String password;

    private String currency = "PLN"; // Domyślna waluta [cite: 560, 574]
}