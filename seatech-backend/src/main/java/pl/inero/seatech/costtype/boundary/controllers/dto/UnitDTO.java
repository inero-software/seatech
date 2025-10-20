package pl.inero.seatech.costtype.boundary.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
public class UnitDTO {

    public UnitDTO(String name) {
        this.name = name;
        this.decimalPlaces = 0;
        this.stepSize = null;
    }

    private String name;

    private Integer decimalPlaces;

    private BigDecimal stepSize;
}
