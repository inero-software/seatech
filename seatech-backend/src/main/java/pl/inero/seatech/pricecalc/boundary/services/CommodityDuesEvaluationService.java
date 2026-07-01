package pl.inero.seatech.pricecalc.boundary.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.inero.seatech.commons.utils.BigDecimalUtils;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Provision;
import pl.inero.seatech.noa.entity.Quantity;
import pl.inero.seatech.pricecalc.dto.ProvisionPriceDTO;
import pl.inero.seatech.pricecalc.dto.QuantityDTO;
import pl.inero.seatech.pricecalc.dto.RecipientDues;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommodityDuesEvaluationService {
    private final PriceCalculationService priceCalculationService;

    private record TempProvisionData(UUID costTypeBid, BigDecimal tons, BigDecimal price, String currency, String recipient, BigDecimal costTypePrice) {}

    private Map<String, List<TempProvisionData>> summarizeCommoditiesByRecipient(List<Provision> allProvisions) {
        return allProvisions.stream()
                .filter(p -> p.getCostType().getCategory() == CostCategory.COMMODITY_DUE)
                .map(p -> new TempProvisionData(
                        p.getCostType().getBid(),
                        p.getQuantities().stream()
                                .map(Quantity::getValue)
                                .reduce(BigDecimal.ONE, BigDecimal::multiply),
                        p.getPrice(),
                        p.getCostType().getCurrency(),
                        Optional.ofNullable(p.getRecipient()).orElse(""),
                        p.getCostType().getPrice()
                ))
                .collect(Collectors.groupingBy(TempProvisionData::recipient));
    }

    private void addIspsFeeForRecipients(Map<String, List<TempProvisionData>> tempDataByRecipient, Map<String, CostType> ispsFeeByCurrency) {
        tempDataByRecipient.forEach((recipient, dues) -> {
            Map<String, BigDecimal> totalTonsByCurrency = dues.stream()
                    .filter(d -> d.currency() != null)
                    .collect(Collectors.groupingBy(
                            TempProvisionData::currency,
                            Collectors.mapping(TempProvisionData::tons, Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))
                    ));

            totalTonsByCurrency.forEach((currency, totalTons) -> {
                CostType ispsFee = ispsFeeByCurrency.get(currency);

                if (ispsFee != null && totalTons.compareTo(BigDecimal.ZERO) > 0) {
                    dues.add(new TempProvisionData(
                            ispsFee.getBid(),
                            totalTons,
                            ispsFee.getPrice().multiply(totalTons),
                            currency,
                            recipient,
                            ispsFee.getPrice()
                    ));
                }
            });
        });
    }

    private RecipientDues tempDataToRecipientDues(String recipient, List<TempProvisionData> tempDues) {
        Map<String, BigDecimal> totalByCurrency = tempDues.stream()
                .filter(d -> d.currency() != null)
                .collect(Collectors.groupingBy(
                        TempProvisionData::currency,
                        Collectors.mapping(TempProvisionData::price, Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))
                ));

        List<ProvisionPriceDTO> dues = tempDues.stream()
                .map(temp -> {
                    List<QuantityDTO> quantities = List.of(
                            new QuantityDTO(BigDecimalUtils.bigDecimalToCurrencyString(temp.tons), "ton")
                    );

                    return new ProvisionPriceDTO(
                            temp.costTypeBid(),
                            BigDecimalUtils.bigDecimalToCurrencyString(temp.price),
                            temp.currency(),
                            temp.costTypePrice != null ? BigDecimalUtils.bigDecimalToCurrencyString(temp.costTypePrice) : null,
                            quantities
                    );
                })
                .toList();

        return new RecipientDues(dues, priceCalculationService.formatTotals(totalByCurrency), recipient);
    }

    public List<RecipientDues> getCommodityDues(Entry entry, Map<String, CostType> ispsFeeByCurrency) {
        List<Provision> provisions = entry.getProvisions();
        if (provisions == null) {
            return List.of();
        }

        Map<String, List<TempProvisionData>> tempDataByRecipient = summarizeCommoditiesByRecipient(provisions);
        addIspsFeeForRecipients(tempDataByRecipient, ispsFeeByCurrency);

        return tempDataByRecipient.entrySet().stream()
                .map(pair -> tempDataToRecipientDues(pair.getKey(), pair.getValue()))
                .toList();
    }
}
