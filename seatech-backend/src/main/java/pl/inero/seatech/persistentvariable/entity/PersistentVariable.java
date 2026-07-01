package pl.inero.seatech.persistentvariable.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;

@Entity
@EqualsAndHashCode(of = "name")
@NoArgsConstructor
@Getter
@Setter
@AllArgsConstructor
public class PersistentVariable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private String name;
    private String value;
}
