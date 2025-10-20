package pl.inero.seatech.noa.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.AuditJoinTable;
import org.hibernate.envers.Audited;
import pl.inero.seatech.costtype.entity.Unit;

import java.math.BigDecimal;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Audited
public class Quantity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "provision_id", nullable = false)
    @AuditJoinTable(name = "provision_aud")
    private Provision provision;

    @ManyToOne
    @JoinColumn(name = "unit_id")
    private Unit unit;

    private BigDecimal value;

    public Quantity(Provision provision, Unit unit, BigDecimal value) {
        this.provision = provision;
        this.unit = unit;
        this.value = value;
    }
}
