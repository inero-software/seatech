package pl.inero.seatech.costtype.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeIntervalDTO;
import pl.inero.seatech.costtype.control.validators.ValidIntervals;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Audited
@AllArgsConstructor
public class PlannedPriceUpdate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private LocalDateTime date;

    private BigDecimal price;

    @OneToMany(mappedBy = "plannedPriceUpdate", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PlannedPriceUpdateInterval> intervals;

    @OneToOne
    @JoinColumn(name = "cost_type_id", nullable = false)
    private CostType costType;

    public PlannedPriceUpdate(LocalDateTime date, BigDecimal price, CostType costType) {
        this.date = date;
        this.price = price;
        this.costType = costType;
    }
}
