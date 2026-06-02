package pk.ni.pasir_kacprzak_krzysztof.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "`groups`") // group to zarezerwowane słowo w SQL
public class Group {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name; // Nazwa grupy

    @ManyToOne
    @JoinColumn(name = "owner_id")
    private User owner; // Właściciel grupy (zwykły User)

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Membership> memberships; // Lista członków grupy

    @Transient // Nie zapisujemy tego jako osobnej kolumny w bazie
    public Long getOwnerId() {
        return owner != null ? owner.getId() : null;
    }
}