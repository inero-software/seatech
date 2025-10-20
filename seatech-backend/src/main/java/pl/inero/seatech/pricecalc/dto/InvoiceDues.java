package pl.inero.seatech.pricecalc.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class InvoiceDues {
    private List<RecipientDues> commodityDues;
    private List<ProvisionPriceDTO> shippingDues;
    private List<ProvisionPriceDTO> sharedShippingDues;
    private RecipientDues serviceDues;
    // totals: currency -> amount
    private Map<String, String> commodityDuesTotals;
    private Map<String, String> shippingDuesTotals;
    private Map<String, String> sharedShippingDuesTotals;
    private Map<String, String> duesTotals;
    private boolean shippingDuesBasedOnAis;
}
