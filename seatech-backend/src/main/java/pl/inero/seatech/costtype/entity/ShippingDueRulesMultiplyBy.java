package pl.inero.seatech.costtype.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@Entity
@Audited
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class ShippingDueRulesMultiplyBy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "shipping_due_rules_id", nullable = false)
    private ShippingDueRules shippingDueRules;

    @Enumerated(EnumType.STRING)
    private ShippingDueRuleValueToMultiply valueToMultiplyBy;
    private BigDecimal valueOffset;
    private BigDecimal valueMinimum;
}
