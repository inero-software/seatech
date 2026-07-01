package pl.inero.seatech.pricecalc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class QuantityDTO {
    private String amount;
    private String unit;
}

