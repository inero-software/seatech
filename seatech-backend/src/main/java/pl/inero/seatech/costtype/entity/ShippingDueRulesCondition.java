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
public class ShippingDueRulesCondition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "shipping_due_rules_id", nullable = false)
    private ShippingDueRules shippingDueRules;

    @Enumerated(EnumType.STRING)
    private ShippingDueRuleValueToCheck valueToCheck;

    private BigDecimal numValueToCompare; // Used if valueToCheck is ENTRIES or DAYS
    private String strValueToCompare; // Used if valueToCheck is SHIP_TYPE

    @Enumerated(EnumType.STRING)
    private ShippingDueRuleOperation operation;
}
