package pl.inero.seatech.pricecalc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
public class RecipientDues {
    List<ProvisionPriceDTO> dues;
    Map<String, String> totals;
    String recipient;
}
