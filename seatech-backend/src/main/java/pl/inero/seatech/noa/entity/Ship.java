package pl.inero.seatech.noa.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Audited
public class Ship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(columnDefinition = "bpchar")
    private String imo;

    private String name;
    private String owner;

    @ManyToOne
    @JoinColumn(name = "ship_type")
    private ShipType shipType;
    private String shipTypeOther;

    @Column(columnDefinition = "bpchar")
    private String nationalityCode;
    private String callSign;

    private BigDecimal netTonnage;
    private BigDecimal grossTonnage;
    private BigDecimal deadweight;
    private BigDecimal length;

    @ElementCollection(targetClass = LocalDateTime.class)
    @Column(name = "departure", nullable = false)
    @OrderBy("DESC")
    private List<LocalDateTime> unusedAisDepartureTimes;
}
