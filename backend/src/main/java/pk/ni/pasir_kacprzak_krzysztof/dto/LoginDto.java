package pk.ni.pasir_kacprzak_krzysztof.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginDto {

    @NotBlank(message = "Email nie może być pusty")
    @Email(message = "Podaj poprawny adres email")
    private String email;

    @NotBlank(message = "Hasło nie może być puste")
    private String password;
}