package pl.inero.seatech.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import org.apache.commons.lang3.StringUtils;
import org.hibernate.envers.Audited;
import pl.inero.seatech.company.entity.Company;

import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "userId")
@Audited
@AllArgsConstructor
public class UserData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "company_id")
    private Company company;

    private String givenName;
    private String familyName;

    private UUID userId;
    private boolean portStaffMember;

    public String getFullName() {
        return StringUtils.trimToEmpty(givenName) + " " + StringUtils.trimToEmpty(familyName);
    }

    public UserData(UUID userId, String givenName, String familyName, Company company, boolean portStaffMember) {
        this.userId = userId;
        this.givenName = givenName;
        this.familyName = familyName;
        this.company = company;
        this.portStaffMember = portStaffMember;
    }

    public UserData(UUID userId, Company company) {
        this.userId = userId;
        this.company = company;
    }
}

