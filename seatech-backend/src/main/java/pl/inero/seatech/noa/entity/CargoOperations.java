package pl.inero.seatech.noa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Audited
@EqualsAndHashCode(of = "value")
public class CargoOperations {
    @Id
    String value;
    int priority;
}
