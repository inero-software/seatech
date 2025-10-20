package pl.inero.seatech.costtype.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Audited
@AllArgsConstructor
public class PlannedPriceUpdateInterval {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "planned_price_update_id", nullable = false)
    private PlannedPriceUpdate plannedPriceUpdate;

    private BigDecimal fromValue;
    private BigDecimal toValue;
    private BigDecimal price;

    public PlannedPriceUpdateInterval(BigDecimal fromValue, BigDecimal toValue, BigDecimal price, PlannedPriceUpdate plannedPriceUpdate) {
        this.fromValue = fromValue;
        this.toValue = toValue;
        this.price = price;
        this.plannedPriceUpdate = plannedPriceUpdate;
    }
}
