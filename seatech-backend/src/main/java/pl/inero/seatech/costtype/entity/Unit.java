package pl.inero.seatech.costtype.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Audited
public class Unit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private String name;

    private Integer decimalPlaces;

    private BigDecimal stepSize;

    public Unit(String name, Integer decimalPlaces, BigDecimal stepSize) {
        this.name = name;
        this.decimalPlaces = decimalPlaces;
        this.stepSize = stepSize;
    }
}
