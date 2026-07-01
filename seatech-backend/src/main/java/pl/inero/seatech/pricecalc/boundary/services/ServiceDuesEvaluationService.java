package pl.inero.seatech.pricecalc.boundary.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.utils.BigDecimalUtils;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Provision;
import pl.inero.seatech.pricecalc.dto.ProvisionPriceDTO;
import pl.inero.seatech.pricecalc.dto.QuantityDTO;
import pl.inero.seatech.pricecalc.dto.RecipientDues;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ServiceDuesEvaluationService {
    private final PriceCalculationService priceCalculationService;

    private String getServiceInvoiceRecipientName(Entry entry) {
        String issuer = SafeAccess.getOrNull(entry.getIssuer(), i -> i.getCompany().getName());
        if (issuer == null)
            issuer = SafeAccess.getOrNull(entry.getIssuer(), UserData::getFullName);
        if (issuer == null) issuer = "";

        return issuer;
    }

    public RecipientDues getServiceDues(Entry entry) {
        List<Provision> allProvisions = entry.getProvisions();
        if (allProvisions == null) {
            return null;
        }

        List<ProvisionPriceDTO> serviceDues = allProvisions.stream()
                .filter(p -> p.getCostType().getCategory() == CostCategory.SERVICE)
                .map(p -> {
                    String pricePer = BigDecimalUtils.bigDecimalToCurrencyString(p.getCostType().getPrice());

                    List<QuantityDTO> quantities = null;
                    if (p.getQuantities() != null && !p.getQuantities().isEmpty()) {
                        quantities = p.getQuantities().stream()
                                .map(q -> new QuantityDTO(
                                        q.getValue() != null ? BigDecimalUtils.bigDecimalToCurrencyString(q.getValue()) : null,
                                        SafeAccess.getOrNull(q.getUnit(), u -> u.getName())
                                ))
                                .collect(Collectors.toList());
                    }

                    return new ProvisionPriceDTO(
                            p.getCostType().getBid(),
                            BigDecimalUtils.bigDecimalToCurrencyString(p.getPrice()),
                            p.getCostType().getCurrency(),
                            pricePer,
                            quantities
                    );
                })
                .toList();

        if (serviceDues.isEmpty()) {
            return null;
        }

        Map<String, BigDecimal> servicesTotals = priceCalculationService.sumPricesByCategory(allProvisions, CostCategory.SERVICE::equals);

        return new RecipientDues(serviceDues, priceCalculationService.formatTotals(servicesTotals), getServiceInvoiceRecipientName(entry));
    }
}
