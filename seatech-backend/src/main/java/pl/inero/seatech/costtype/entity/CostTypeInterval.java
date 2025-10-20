package pl.inero.seatech.costtype.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Audited
@AllArgsConstructor
public class CostTypeInterval {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "cost_type_id", nullable = false)
    private CostType costType;

    private BigDecimal fromValue;
    private BigDecimal toValue;
    private BigDecimal price;

    public CostTypeInterval(BigDecimal fromValue, BigDecimal toValue, BigDecimal price, CostType costType) {
        this.fromValue = fromValue;
        this.toValue = toValue;
        this.price = price;
        this.costType = costType;
    }
}
