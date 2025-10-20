package pl.inero.seatech.costtype.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Audited
@AllArgsConstructor
public class Translation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(columnDefinition = "text")
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(columnDefinition = "bpchar")
    private String locale;

    @ManyToOne
    @JoinColumn(name = "cost_type_id")
    private CostType costType;

    public Translation(String name, String description, String locale, CostType costType) {
        this.name = name;
        this.description = description;
        this.locale = locale;
        this.costType = costType;
    }
}
