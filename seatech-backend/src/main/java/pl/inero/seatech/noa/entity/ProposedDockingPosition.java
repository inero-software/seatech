package pl.inero.seatech.noa.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.AuditJoinTable;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Audited
public class ProposedDockingPosition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne
    @JoinColumn(name = "entry_id", nullable = false)
    @AuditJoinTable(name = "entry_aud")
    private Entry entry;
    private BigDecimal width;
    private BigDecimal height;
    private BigDecimal x;
    private BigDecimal y;
    private BigDecimal rotation;
}
