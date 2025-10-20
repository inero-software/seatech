package pl.inero.seatech.noa.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.AuditJoinTable;
import org.hibernate.envers.Audited;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.noa.boundary.controllers.dto.CommodityDirection;

import java.math.BigDecimal;
import java.util.List;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Audited
public class Provision {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "entry_id", nullable = false)
    @AuditJoinTable(name = "entry_aud")
    private Entry entry;

    @ManyToOne
    @JoinColumn(name = "cost_type_id")
    private CostType costType;

    @OneToMany(mappedBy = "provision", cascade = CascadeType.ALL, orphanRemoval = true)
    @AuditJoinTable(name = "quantity_aud")
    private List<Quantity> quantities;

    BigDecimal price;
    String recipient;

    @Enumerated(EnumType.STRING)
    CommodityDirection commodityDirection;
}
