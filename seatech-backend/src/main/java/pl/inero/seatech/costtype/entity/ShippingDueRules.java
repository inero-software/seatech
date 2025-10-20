package pl.inero.seatech.costtype.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

import java.util.List;

@Entity
@Audited
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class ShippingDueRules {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @OneToOne
    @JoinColumn(name = "cost_type_id", nullable = false)
    private CostType costType;

    private boolean perNoa;
    private boolean anyCondition;

    @OneToMany(mappedBy = "shippingDueRules", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ShippingDueRulesCondition> conditions;

    @OneToMany(mappedBy = "shippingDueRules", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ShippingDueRulesMultiplyBy> multipliers;
}
