package pl.inero.seatech.pricecalc.boundary.services;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.CostTypeTag;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.pricecalc.dto.InvoiceDues;
import pl.inero.seatech.pricecalc.dto.ProvisionPriceDTO;
import pl.inero.seatech.pricecalc.dto.RecipientDues;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InvoiceDuesService {
    private final CostTypeRepository costTypeRepository;
    private final CommodityDuesEvaluationService commodityDuesEvaluationService;
    private final PriceCalculationService priceCalculationService;
    private final ShippingDuesEvaluationService shippingDuesEvaluationService;
    private final ServiceDuesEvaluationService serviceDuesEvaluationService;

    private void sortInvoiceDuesLists(InvoiceDues invoiceDues) {
        if (invoiceDues.getServiceDues() != null) {
            invoiceDues.getServiceDues().setDues(
                    invoiceDues.getServiceDues().getDues().stream()
                            .sorted(Comparator.comparing(ProvisionPriceDTO::getCurrency))
                            .toList()
            );
        }
        invoiceDues.setCommodityDues(
                invoiceDues.getCommodityDues().stream()
                        .sorted(Comparator.comparing(RecipientDues::getRecipient))
                        .toList()
        );
        invoiceDues.getCommodityDues().forEach(recipientDues ->
                recipientDues.setDues(
                        recipientDues.getDues().stream()
                                .sorted(Comparator.comparing(ProvisionPriceDTO::getCurrency))
                                .toList()
                )
        );
    }

    private Map<String, BigDecimal> registerCommodityDues(InvoiceDues invoiceDues, Entry entry) {
        Map<String, CostType> ispsFeeByCurrency = costTypeRepository.findAllByTag(CostTypeTag.ISPS_FEE).stream()
                .collect(Collectors.toMap(CostType::getCurrency, ct -> ct));

        List<RecipientDues> commodityDues = commodityDuesEvaluationService.getCommodityDues(entry, ispsFeeByCurrency);

        Map<String, BigDecimal> commoditiesTotals = commodityDues.stream()
                .map(RecipientDues::getTotals)
                .map(
                        totals -> totals.entrySet().stream()
                                .collect(Collectors.toMap(Map.Entry::getKey, e -> new BigDecimal(e.getValue())))
                )
                .reduce(new HashMap<>(), priceCalculationService::addTotalsByCurrency);

        invoiceDues.setCommodityDues(commodityDues);
        invoiceDues.setCommodityDuesTotals(priceCalculationService.formatTotals(commoditiesTotals));

        return commoditiesTotals;
    }

    private Map<String, BigDecimal> registerShippingDues(InvoiceDues invoiceDues, Entry entry, List<CostType> shippingDuesCostTypes) {
        Pair<Boolean, List<ProvisionPriceDTO>> shippingDuesPair = shippingDuesEvaluationService.calculateShippingDues(entry, shippingDuesCostTypes);
        boolean shippingDuesBasedOnAis = shippingDuesPair.getLeft();
        List<ProvisionPriceDTO> shippingDues = shippingDuesPair.getRight();
        Map<String, BigDecimal> shippingDuesTotals = priceCalculationService.sumPrices(shippingDues);

        invoiceDues.setShippingDues(shippingDues);
        invoiceDues.setShippingDuesBasedOnAis(shippingDuesBasedOnAis);
        invoiceDues.setShippingDuesTotals(priceCalculationService.formatTotals(shippingDuesTotals));

        return shippingDuesTotals;
    }

    private void registerSharedShippingDues(InvoiceDues invoiceDues, Entry entry, List<CostType> shippingDuesCostTypes) {
        List<ProvisionPriceDTO> sharedShippingDues = shippingDuesEvaluationService.calculateSharedShippingDues(entry.getNoa(), shippingDuesCostTypes);
        Map<String, BigDecimal> sharedShippingDuesTotals = priceCalculationService.sumPrices(sharedShippingDues);

        invoiceDues.setSharedShippingDues(sharedShippingDues);
        invoiceDues.setSharedShippingDuesTotals(priceCalculationService.formatTotals(sharedShippingDuesTotals));
    }

    private Map<String, BigDecimal> registerServiceDues(InvoiceDues invoiceDues, Entry entry) {
        RecipientDues serviceDues = serviceDuesEvaluationService.getServiceDues(entry);
        invoiceDues.setServiceDues(serviceDues);

        if (serviceDues == null) {
            return Map.of();
        }

        return serviceDues.getTotals().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> new BigDecimal(e.getValue())));
    }

    public InvoiceDues getInvoiceDues(Entry entry) {
        InvoiceDues invoiceDues = new InvoiceDues();

        List<CostType> shippingDuesCostTypes = costTypeRepository.findAllByCategory(CostCategory.SHIPPING_DUE);

        Map<String, BigDecimal> commoditiesTotals = registerCommodityDues(invoiceDues, entry);
        Map<String, BigDecimal> shippingDuesTotals = registerShippingDues(invoiceDues, entry, shippingDuesCostTypes);
        Map<String, BigDecimal> serviceDuesTotals = registerServiceDues(invoiceDues, entry);
        registerSharedShippingDues(invoiceDues, entry, shippingDuesCostTypes);

        Map<String, BigDecimal> totals = priceCalculationService.addTotalsByCurrency(commoditiesTotals, shippingDuesTotals);
        totals = priceCalculationService.addTotalsByCurrency(totals, serviceDuesTotals);

        invoiceDues.setDuesTotals(priceCalculationService.formatTotals(totals));

        sortInvoiceDuesLists(invoiceDues);
        return invoiceDues;
    }
}
