package pl.inero.seatech.company.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;
import org.hibernate.envers.Audited;

import java.util.UUID;

@Entity
@EqualsAndHashCode(of = "bid")
@NoArgsConstructor
@Getter
@Setter
@Audited
public class Company {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Setter(AccessLevel.NONE)
    private UUID bid = UUID.randomUUID();

    private String name;

    private String emailAddress;

    public Company(String name) {
        this.name = name;
    }

    public Company(String name, String emailAddress) {
        this.name = name;
        this.emailAddress = emailAddress;
    }
}
