package pl.inero.seatech.pricecalc.boundary.services;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.CostTypeTag;
import pl.inero.seatech.noa.boundary.controllers.dto.EntryDTO;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.pricecalc.dto.AggregateInvoiceDues;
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
                            .sorted(Comparator.comparing(ProvisionPriceDTO::getCurrency,
                                    Comparator.nullsLast(Comparator.naturalOrder())))
                            .toList());
        }
        invoiceDues.setCommodityDues(
                invoiceDues.getCommodityDues().stream()
                        .sorted(Comparator.comparing(RecipientDues::getRecipient,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList());
        invoiceDues.getCommodityDues().forEach(recipientDues -> recipientDues.setDues(
                recipientDues.getDues().stream()
                        .sorted(Comparator.comparing(ProvisionPriceDTO::getCurrency,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList()));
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

    private void registerSharedShippingDues(AggregateInvoiceDues invoiceDues, Noa noa, List<CostType> shippingDuesCostTypes) {
        List<ProvisionPriceDTO> sharedShippingDues = shippingDuesEvaluationService.calculateSharedShippingDues(noa, shippingDuesCostTypes);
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

        Map<String, BigDecimal> totals = priceCalculationService.addTotalsByCurrency(commoditiesTotals, shippingDuesTotals);
        totals = priceCalculationService.addTotalsByCurrency(totals, serviceDuesTotals);

        invoiceDues.setDuesTotals(priceCalculationService.formatTotals(totals));

        sortInvoiceDuesLists(invoiceDues);
        return invoiceDues;
    }

    private void sumEntryTotalsToAggregate(List<InvoiceDues> entryDues, AggregateInvoiceDues aggregateInvoiceDues) {
        Map<String, BigDecimal> shippingDuesTotals = new HashMap<>();
        Map<String, BigDecimal> duesTotals = new HashMap<>();

        for (InvoiceDues invoiceDues : entryDues) {
            shippingDuesTotals = priceCalculationService.addFormattedTotals(invoiceDues.getShippingDuesTotals(), shippingDuesTotals);
            duesTotals = priceCalculationService.addFormattedTotals(invoiceDues.getDuesTotals(), duesTotals);
        }

        shippingDuesTotals = priceCalculationService.addFormattedTotals(aggregateInvoiceDues.getSharedShippingDuesTotals(), shippingDuesTotals);
        duesTotals = priceCalculationService.addFormattedTotals(aggregateInvoiceDues.getSharedShippingDuesTotals(), duesTotals);

        aggregateInvoiceDues.setShippingDuesTotals(priceCalculationService.formatTotals(shippingDuesTotals));
        aggregateInvoiceDues.setDuesTotals(priceCalculationService.formatTotals(duesTotals));
    }

    private void sumEntryRecipientTotalsToAggregate(List<InvoiceDues> entryDues, AggregateInvoiceDues aggregateInvoiceDues) {
        Map<String, Map<String, BigDecimal>> recipientTotalsMap = new HashMap<>();

        for (InvoiceDues invoiceDues : entryDues) {
            if (invoiceDues.getCommodityDues() == null) {
                continue;
            }

            for (RecipientDues recipientDues : invoiceDues.getCommodityDues()) {
                String recipient = recipientDues.getRecipient();
                Map<String, BigDecimal> currentTotals = recipientTotalsMap.getOrDefault(recipient, new HashMap<>());

                currentTotals = priceCalculationService.addFormattedTotals(recipientDues.getTotals(), currentTotals);
                recipientTotalsMap.put(recipient, currentTotals);
            }
        }

        Map<String, Map<String, String>> formattedRecipientTotalsMap = recipientTotalsMap.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> priceCalculationService.formatTotals(e.getValue())
                ));

        aggregateInvoiceDues.setRecipientTotals(formattedRecipientTotalsMap);
    }

    public AggregateInvoiceDues getAggregateInvoiceDues(List<EntryDTO> entries, Noa noa) {
        List<InvoiceDues> entryDues = entries.stream()
                .map(EntryDTO::getInvoiceDues)
                .toList();

        return getAggregateInvoiceDuesByInvoiceDues(entryDues, noa);
    }

    public AggregateInvoiceDues getAggregateInvoiceDuesByInvoiceDues(List<InvoiceDues> entryDues, Noa noa) {
        AggregateInvoiceDues aggregateInvoiceDues = new AggregateInvoiceDues();
        List<CostType> shippingDuesCostTypes = costTypeRepository.findAllByCategory(CostCategory.SHIPPING_DUE);

        registerSharedShippingDues(aggregateInvoiceDues, noa, shippingDuesCostTypes);
        sumEntryTotalsToAggregate(entryDues, aggregateInvoiceDues);
        sumEntryRecipientTotalsToAggregate(entryDues, aggregateInvoiceDues);

        for (InvoiceDues invoiceDues : entryDues) {
            invoiceDues.setSharedShippingDues(aggregateInvoiceDues.getSharedShippingDues());
            invoiceDues.setSharedShippingDuesTotals(aggregateInvoiceDues.getSharedShippingDuesTotals());
        }

        return aggregateInvoiceDues;
    }
}
