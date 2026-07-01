package pl.inero.seatech.noa.boundary.controllers.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;
import pl.inero.seatech.noa.control.validators.Imo;
import pl.inero.seatech.noa.entity.ShipType;

import java.math.BigDecimal;

/**
 * Ship DTO (Data Transfer Object)
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ShipDTO {
    @Imo
    private String imo;

    @Length(min = 2, max = 255)
    private String name;

    @Length(min = 2, max = 255)
    private String owner;

    private String shipType; // Must be one of the values from ShipType entity

    private String shipTypeOther;

    @Pattern(regexp = "^[A-Z]{2}$")
    private String nationalityCode;

    @Length(min = 1, max = 50)
    private String callSign;

    @Min(0)
    private BigDecimal netTonnage;

    @Min(0)
    private BigDecimal grossTonnage;

    @Min(0)
    private BigDecimal deadweight;

    @Min(0)
    private BigDecimal length;
}

