package pk.ni.pasir_kacprzak_krzysztof.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "memberships")
public class Membership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "group_id")
    private Group group; // Grupa, do której należy użytkownik

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user; // Użytkownik będący członkiem
}