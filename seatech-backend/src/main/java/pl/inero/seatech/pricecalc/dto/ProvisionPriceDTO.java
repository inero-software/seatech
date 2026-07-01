package pl.inero.seatech.pricecalc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
public class ProvisionPriceDTO {
    private UUID bid;
    private String price;
    private String currency;
    private String pricePer;
    private List<QuantityDTO> quantities;
}
