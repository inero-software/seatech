package pl.inero.seatech.pricecalc.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class AggregateInvoiceDues {
    // Shipping dues calculated per NoA
    private List<ProvisionPriceDTO> sharedShippingDues;
    private Map<String, String> sharedShippingDuesTotals;

    // Totals of all entries in NoA
    private Map<String, String> shippingDuesTotals;
    private Map<String, String> duesTotals;

    // recipient -> (currency -> amount)
    private Map<String, Map<String, String>> recipientTotals;
}
