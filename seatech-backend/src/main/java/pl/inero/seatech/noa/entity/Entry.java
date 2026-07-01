package pl.inero.seatech.noa.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.AuditJoinTable;
import org.hibernate.envers.Audited;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.quay.entity.Quay;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Audited
@Getter
@Setter

public class Entry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Setter(AccessLevel.NONE)
    private UUID bid = UUID.randomUUID();

    @ManyToOne
    @JoinColumn(name = "noa_id", nullable = false)
    @AuditJoinTable(name = "noa_aud")
    private Noa noa;

    private LocalDateTime eta;
    private LocalDateTime etd;

    private LocalDateTime aisArrival;
    private LocalDateTime aisDeparture;

    private BigDecimal maxDraftArrival;
    private BigDecimal maxDraftDeparture;

    private Boolean completed = Boolean.FALSE;

    private String purpose;

    /**
     * format: "YYYY/num1/num2" - num1 is the number of NoA this year, starting from 1, num2 is the number of entry in this NoA, for example: 2025/42/3
     */
    @Column(columnDefinition = "bpchar")
    private String berthNumber;
    private String nextPort;
    private String nextPortCountryCode;
    private String nextPortCode;
    private String lastPort;
    private String lastPortCountryCode;
    private String lastPortCode;

    @Column(columnDefinition = "text")
    private String remarks;

    @ManyToOne
    @JoinColumn(name = "cargo_operations")
    private CargoOperations cargoOperations;

    @Column(columnDefinition = "text")
    private String cargoOperationsNotes;

    @ManyToOne
    @JoinColumn(name = "quay_id")
    private Quay quay;

    private Integer bollardFrom;
    private Integer bollardTo;

    @OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @AuditJoinTable(name = "provision_aud")
    private List<Provision> provisions;

    @Enumerated(EnumType.STRING)
    private NoaState state;

    private String rejectionComment;

    @ManyToOne(cascade = {CascadeType.MERGE})
    @JoinColumn(name = "issuer_id")
    private UserData issuer;

    public Company getIssuerCompany() {
        return SafeAccess.getOrNull(issuer, UserData::getCompany);
    }

}
