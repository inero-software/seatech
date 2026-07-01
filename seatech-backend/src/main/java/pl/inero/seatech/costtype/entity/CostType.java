package pl.inero.seatech.costtype.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import pl.inero.seatech.quay.entity.Quay;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Entity
@EqualsAndHashCode(of = "bid")
@NoArgsConstructor
@Getter
@Setter
@Audited
@AllArgsConstructor
public class CostType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Setter(AccessLevel.NONE)
    private UUID bid = UUID.randomUUID();

    private BigDecimal price;

    @Column(columnDefinition = "bpchar(3)")
    private String currency;

    @Enumerated(EnumType.STRING)
    private CostCategory category;

    @Enumerated(EnumType.STRING)
    private CostTypeTag tag;

    @OneToOne(mappedBy = "costType", cascade = CascadeType.ALL, orphanRemoval = true)
    private PlannedPriceUpdate plannedPriceUpdate;

    @ManyToMany
    @JoinTable(
            name = "cost_type_unit",
            joinColumns = @JoinColumn(name = "cost_type_id"),
            inverseJoinColumns = @JoinColumn(name = "unit_id")
    )
    private List<Unit> units;

    @ManyToMany
    @JoinTable(
            name = "cost_type_quay",
            joinColumns = @JoinColumn(name = "cost_type_id"),
            inverseJoinColumns = @JoinColumn(name = "quay_id")
    )
    private List<Quay> quays;

    @OneToMany(mappedBy = "costType", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Translation> translations;

    @Enumerated(EnumType.STRING)
    private IntervalsNoaField intervalsNoaField;

    @OneToMany(mappedBy = "costType", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("toValue ASC")
    private List<CostTypeInterval> intervals;

    private boolean disabled;
    private int priority;

    @OneToOne(mappedBy = "costType", cascade = CascadeType.ALL, orphanRemoval = true)
    private ShippingDueRules shippingDueRules;

    /**
     * Year and month are meaningful, day is ignored and should always be set to 1.
     */
    private LocalDate month;

    // Constructor for InitialFixture
    public CostType(BigDecimal price, String currency, List<Unit> units, CostCategory category, CostTypeTag tag, List<Quay> quays) {
        this.price = price;
        this.currency = currency;
        this.category = category;
        this.units = units;
        this.tag = tag;
        this.quays = quays;
        this.disabled = false;
    }
}
