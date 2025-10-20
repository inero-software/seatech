package pl.inero.seatech.quay.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@EqualsAndHashCode(of = "bid")
@NoArgsConstructor
@Getter
@Setter
@Audited
public class Quay {
    @Id
    private int id;

    @Setter(AccessLevel.NONE)
    private UUID bid = UUID.randomUUID();

    private int bollardsFrom;
    private int bollardsTo;
    private BigDecimal depth;
    private String quayName;

    // All but uuid
    public Quay(int id, int bollardsFrom, int bollardsTo, BigDecimal depth, String quayName) {
        this.id = id;
        this.bollardsFrom = bollardsFrom;
        this.bollardsTo = bollardsTo;
        this.depth = depth;
        this.quayName = quayName;
    }
}
