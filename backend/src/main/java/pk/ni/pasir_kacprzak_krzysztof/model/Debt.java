package pk.ni.pasir_kacprzak_krzysztof.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "debts")
public class Debt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double amount;

    private String title; // Opis transakcji/długu

    public String getTitle() {
        return title != null ? title : "Brak opisu";
    }

    @ManyToOne
    @JoinColumn(name = "debtor_id")
    private User debtor; // Dłużnik (ten, który ma oddać kasę)

    @ManyToOne
    @JoinColumn(name = "creditor_id")
    private User creditor; // Wierzyciel (ten, który odzyska kasę)

    @ManyToOne
    @JoinColumn(name = "group_id")
    private Group group; // Grupa, w ramach której powstał dług

    private boolean paidByDebtor = false;

    private boolean confirmedByCreditor = false;
}