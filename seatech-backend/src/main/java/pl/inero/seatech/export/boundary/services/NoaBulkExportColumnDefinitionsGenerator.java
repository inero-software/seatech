package pl.inero.seatech.export.boundary.services;

import org.apache.commons.lang3.StringUtils;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.MessageSource;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.export.boundary.controllers.dto.ExportColumn;
import pl.inero.seatech.noa.entity.CargoOperations;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.pricecalc.dto.AggregateInvoiceDues;
import pl.inero.seatech.pricecalc.dto.InvoiceDues;
import pl.inero.seatech.pricecalc.dto.ProvisionPriceDTO;
import pl.inero.seatech.pricecalc.dto.RecipientDues;
import pl.inero.seatech.quay.entity.Quay;

import pl.inero.seatech.pricecalc.dto.QuantityDTO;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static pl.inero.seatech.commons.utils.MessageUtils.getMessageOrDefault;

public class NoaBulkExportColumnDefinitionsGenerator {
    private final Map<Entry, InvoiceDues> entryToDues;
    private final Map<Noa, AggregateInvoiceDues> noaToDues;
    private final String locale;
    private final MessageSource messageSource;
    private final List<ExportColumn> selectedColumns;

    private final Map<ExportColumn, SpreadsheetColumn> shipColumns;
    private final Map<ExportColumn, SpreadsheetColumn> entryColumns;
    private final Map<ExportColumn, SpreadsheetColumn> noaColumns;

    public NoaBulkExportColumnDefinitionsGenerator(Map<Entry, InvoiceDues> entryToDues, Map<Noa, AggregateInvoiceDues> noaToDues, String locale, MessageSource messageSource, List<ExportColumn> selectedColumns) {
        this.entryToDues = entryToDues;
        this.noaToDues = noaToDues;
        this.locale = locale;
        this.messageSource = messageSource;
        this.selectedColumns = selectedColumns;

        shipColumns = Map.ofEntries(
                Map.entry(ExportColumn.SHIP_IMO, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.imo"),
                        (entry) -> entry.getNoa().getShip().getImo(),
                        false
                )),
                Map.entry(ExportColumn.SHIP_NAME, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.vessel_name"),
                        (entry) -> entry.getNoa().getShip().getName(),
                        false
                )),
                Map.entry(ExportColumn.SHIP_CALL_SIGN, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.call_sign"),
                        (entry) -> entry.getNoa().getShip().getCallSign(),
                        false
                )),
                Map.entry(ExportColumn.SHIP_OWNER, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.owner"),
                        (entry) -> entry.getNoa().getShip().getOwner(),
                        false
                )),
                Map.entry(ExportColumn.SHIP_NATIONALITY, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.nationality"),
                        (entry) -> entry.getNoa().getShip().getNationalityCode(),
                        false
                )),
                Map.entry(ExportColumn.SHIP_TYPE, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.type"),
                        (entry) -> entry.getNoa().getShip().getShipType() != null
                                ? entry.getNoa().getShip().getShipType().getValue()
                                : "",
                        false
                )),
                Map.entry(ExportColumn.SHIP_TYPE_OTHER, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.type_other"),
                        (entry) -> entry.getNoa().getShip().getShipTypeOther(),
                        false
                )),
                Map.entry(ExportColumn.SHIP_GROSS_TONNAGE, SpreadsheetColumn.ofBigDecimal(
                        msg("export.bulk.column.gross_tonnage"),
                        (entry) -> entry.getNoa().getShip().getGrossTonnage(),
                        false
                )),
                Map.entry(ExportColumn.SHIP_NET_TONNAGE, SpreadsheetColumn.ofBigDecimal(
                        msg("export.bulk.column.net_tonnage"),
                        (entry) -> entry.getNoa().getShip().getNetTonnage(),
                        false
                )),
                Map.entry(ExportColumn.SHIP_DEADWEIGHT, SpreadsheetColumn.ofBigDecimal(
                        msg("export.bulk.column.deadweight"),
                        (entry) -> entry.getNoa().getShip().getDeadweight(),
                        false
                )),
                Map.entry(ExportColumn.SHIP_LENGTH, SpreadsheetColumn.ofBigDecimal(
                        msg("export.bulk.column.length"),
                        (entry) -> entry.getNoa().getShip().getLength(),
                        false
                ))
        );

        entryColumns = Map.ofEntries(
                Map.entry(ExportColumn.ENTRY_ARRIVAL_ID, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.arrival_id"),
                        Entry::getBerthNumber,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_STATUS, SpreadsheetColumn.ofEnum(
                        msg("export.bulk.column.status"),
                        Entry::getState,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_ETA, SpreadsheetColumn.ofDateTime(
                        msg("export.bulk.column.eta"),
                        Entry::getEta,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_ETD, SpreadsheetColumn.ofDateTime(
                        msg("export.bulk.column.etd"),
                        Entry::getEtd,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_AIS_ARRIVAL, SpreadsheetColumn.ofDateTime(
                        msg("export.bulk.column.ais_arrival"),
                        Entry::getAisArrival,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_AIS_DEPARTURE, SpreadsheetColumn.ofDateTime(
                        msg("export.bulk.column.ais_departure"),
                        Entry::getAisDeparture,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_ISSUER, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.issuer"),
                        (entry) -> SafeAccess.getOrNull(entry.getIssuer(), UserData::getFullName),
                        false
                )),
                Map.entry(ExportColumn.ENTRY_ISSUER_COMPANY, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.issuer_company"),
                        entry -> SafeAccess.getOrNull(entry.getIssuerCompany(), Company::getName),
                        false
                )),
                Map.entry(ExportColumn.ENTRY_CARGO_OPERATIONS, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.cargo_operations"),
                        (entry) -> SafeAccess.getOrNull(entry.getCargoOperations(), CargoOperations::getValue),
                        false
                )),
                Map.entry(ExportColumn.ENTRY_CARGO_OPERATIONS_NOTES, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.cargo_operations_notes"),
                        Entry::getCargoOperationsNotes,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_LAST_PORT, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.last_port"),
                        Entry::getLastPort,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_LAST_PORT_COUNTRY_CODE, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.last_port_country_code"),
                        Entry::getLastPortCountryCode,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_LAST_PORT_CODE, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.last_port_code"),
                        Entry::getLastPortCode,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_NEXT_PORT, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.next_port"),
                        Entry::getNextPort,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_NEXT_PORT_COUNTRY_CODE, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.next_port_country_code"),
                        Entry::getNextPortCountryCode,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_NEXT_PORT_CODE, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.next_port_code"),
                        Entry::getNextPortCode,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_PURPOSE_OF_CALL, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.purpose_of_call"),
                        Entry::getPurpose,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_REMARKS, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.remarks"),
                        Entry::getRemarks,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_REJECTION_COMMENT, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.rejection_comment"),
                        Entry::getRejectionComment,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_MAX_DRAFT_ARRIVAL, SpreadsheetColumn.ofBigDecimal(
                        msg("export.bulk.column.max_draft_arrival"),
                        Entry::getMaxDraftArrival,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_MAX_DRAFT_DEPARTURE, SpreadsheetColumn.ofBigDecimal(
                        msg("export.bulk.column.max_draft_departure"),
                        Entry::getMaxDraftDeparture,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_QUAY, SpreadsheetColumn.ofString(
                        msg("export.bulk.column.quay"),
                        entry -> SafeAccess.getOrNull(entry.getQuay(), Quay::getQuayName),
                        false
                )),
                Map.entry(ExportColumn.ENTRY_BOLLARD_FROM, SpreadsheetColumn.ofInteger(
                        msg("export.bulk.column.bollard_from"),
                        Entry::getBollardFrom,
                        false
                )),
                Map.entry(ExportColumn.ENTRY_BOLLARD_TO, SpreadsheetColumn.ofInteger(
                        msg("export.bulk.column.bollard_to"),
                        Entry::getBollardTo,
                        false
                ))
        );

        noaColumns = Map.ofEntries(
                Map.entry(ExportColumn.NOA_CREATED_AT, SpreadsheetColumn.ofDateTime(
                        msg("export.bulk.column.created_at"),
                        (entry) -> entry.getNoa().getSentAt(),
                        false
                )),
                Map.entry(ExportColumn.NOA_UPDATED_AT, SpreadsheetColumn.ofDateTime(
                        msg("export.bulk.column.updated_at"),
                        (entry) -> entry.getNoa().getUpdatedAt(),
                        false
                ))
        );
    }

    private String msg(String key) {
        return getMessageOrDefault(key, key, locale, messageSource);
    }

    private String msg(String key, Object... args) {
        try {
            Locale loc = Locale.forLanguageTag(locale);
            return messageSource.getMessage(key, args, loc);
        } catch (NoSuchMessageException e) {
            return key;
        }
    }

    private List<SpreadsheetColumn> getColumns(Map<ExportColumn, SpreadsheetColumn> columnMap, List<ExportColumn> selectedColumns) {
        return selectedColumns.stream()
                .filter(columnMap::containsKey)
                .map(columnMap::get)
                .toList();
    }

    List<SpreadsheetColumn> getShipColumns() {
        return getColumns(shipColumns, selectedColumns);
    }

    List<SpreadsheetColumn> getEntryColumns() {
        return getColumns(entryColumns, selectedColumns);
    }

    List<SpreadsheetColumn> getNoaColumns() {
        return getColumns(noaColumns, selectedColumns);
    }

    private List<SpreadsheetColumn> createColumnsFromHeaders(
            Map<UUID, String> headers,
            BiFunction<UUID, String, SpreadsheetColumn> columnFactory
    ) {
        return headers.entrySet().stream()
                .map(e -> columnFactory.apply(e.getKey(), e.getValue()))
                .toList();
    }

    List<SpreadsheetColumn> getCommoditiesColumns(Map<UUID, String> commodityDuesHeaders) {
        List<SpreadsheetColumn> columns = new ArrayList<>();
        for (Map.Entry<UUID, String> entry : commodityDuesHeaders.entrySet()) {
            columns.add(spreadsheetColumnForCommodityAmount(entry.getKey(), entry.getValue()));
            columns.add(spreadsheetColumnForCommodity(entry.getKey(), entry.getValue()));
        }
        return columns;
    }

    List<SpreadsheetColumn> getServicesColumns(Map<UUID, String> serviceDuesHeaders) {
        List<SpreadsheetColumn> columns = new ArrayList<>();
        for (Map.Entry<UUID, String> entry : serviceDuesHeaders.entrySet()) {
            columns.add(spreadsheetColumnForServiceAmount(entry.getKey(), entry.getValue()));
            columns.add(spreadsheetColumnForService(entry.getKey(), entry.getValue()));
        }
        return columns;
    }

    List<SpreadsheetColumn> getShippingColumns(Map<UUID, String> shippingDuesHeaders, Map<UUID, String> sharedShippingDuesHeaders) {
        List<SpreadsheetColumn> columns = new ArrayList<>();
        columns.addAll(getUnsharedShippingColumns(shippingDuesHeaders));
        columns.addAll(getSharedShippingColumns(sharedShippingDuesHeaders));
        return columns;
    }

    private List<SpreadsheetColumn> getUnsharedShippingColumns(Map<UUID, String> shippingDuesHeaders) {
        return createColumnsFromHeaders(shippingDuesHeaders, this::spreadsheetColumnForUnsharedShipping);
    }

    private List<SpreadsheetColumn> getSharedShippingColumns(Map<UUID, String> sharedShippingDuesHeaders) {
        return createColumnsFromHeaders(sharedShippingDuesHeaders, this::spreadsheetColumnForSharedShipping);
    }

    private String formatQuantities(List<QuantityDTO> quantities) {
        if (quantities == null || quantities.isEmpty()) return null;

        return quantities.stream()
                .map(q -> q.getUnit() != null
                        ? q.getAmount() + " " + q.getUnit()
                        : q.getAmount())
                .collect(Collectors.joining(", "));
    }

    private String findFormattedQuantities(UUID bid, List<ProvisionPriceDTO> dues) {
        if (dues == null) return null;

        return dues.stream()
                .filter(dto -> bid.equals(dto.getBid()))
                .findFirst()
                .map(dto -> formatQuantities(dto.getQuantities()))
                .orElse(null);
    }

    private SpreadsheetColumn spreadsheetColumnForAmount(
            UUID bid,
            String header,
            Function<InvoiceDues, Stream<List<ProvisionPriceDTO>>> duesExtractor
    ) {
        return SpreadsheetColumn.ofString(
                header + " - " + msg("export.bulk.column.amount_suffix"),
                entry -> {
                    InvoiceDues id = entryToDues.get(entry);
                    if (id == null) return null;

                    return duesExtractor.apply(id)
                            .map(dues -> findFormattedQuantities(bid, dues))
                            .filter(Objects::nonNull)
                            .findFirst()
                            .orElse(null);
                },
                false
        );
    }

    private SpreadsheetColumn spreadsheetColumnForCommodityAmount(UUID bid, String header) {
        return spreadsheetColumnForAmount(
                bid,
                header,
                id -> id.getCommodityDues() == null
                        ? Stream.empty()
                        : id.getCommodityDues().stream()
                        .map(RecipientDues::getDues)
        );
    }

    private SpreadsheetColumn spreadsheetColumnForServiceAmount(UUID bid, String header) {
        return spreadsheetColumnForAmount(
                bid,
                header,
                id -> id.getServiceDues() == null
                        ? Stream.empty()
                        : Stream.of(id.getServiceDues().getDues())
        );
    }

    private SpreadsheetColumn spreadsheetColumnForCommodity(UUID bid, String header) {
        return spreadsheetColumnForInvoiceDuesPriceExtractor(header, id -> {
            BigDecimal totalPrice = null;

            for (RecipientDues recipientDues : id.getCommodityDues()) {
                for (ProvisionPriceDTO provisionPriceDTO : recipientDues.getDues()) {
                    if (provisionPriceDTO.getBid().equals(bid)) {
                        totalPrice = totalPrice == null
                                ? new BigDecimal(provisionPriceDTO.getPrice())
                                : totalPrice.add(new BigDecimal(provisionPriceDTO.getPrice()));
                    }
                }
            }

            return totalPrice != null ? totalPrice.toString() : null;
        }, false);
    }

    private SpreadsheetColumn createSpreadsheetColumnForDues(
            UUID bid,
            String header,
            Function<InvoiceDues, List<ProvisionPriceDTO>> duesExtractor,
            boolean mergeByNoa
    ) {
        return spreadsheetColumnForInvoiceDuesPriceExtractor(header, id -> {
            for (ProvisionPriceDTO provisionPriceDTO : duesExtractor.apply(id)) {
                if (provisionPriceDTO.getBid().equals(bid)) {
                    return provisionPriceDTO.getPrice();
                }
            }
            return null;
        }, mergeByNoa);
    }

    private SpreadsheetColumn spreadsheetColumnForService(UUID bid, String header) {
        return createSpreadsheetColumnForDues(bid, header, id -> id.getServiceDues().getDues(), false);
    }

    private SpreadsheetColumn spreadsheetColumnForUnsharedShipping(UUID bid, String header) {
        return createSpreadsheetColumnForDues(bid, header, InvoiceDues::getShippingDues, false);
    }

    private SpreadsheetColumn spreadsheetColumnForSharedShipping(UUID bid, String header) {
        return createSpreadsheetColumnForDues(bid, header, InvoiceDues::getSharedShippingDues, true);
    }

    List<SpreadsheetColumn> getTotalDuesColumns() {
        List<SpreadsheetColumn> columns = new ArrayList<>();

        entryToDues.values().stream()
                .flatMap(id -> id.getDuesTotals().keySet().stream())
                .distinct()
                .forEach(currency -> columns.addAll(getTotalDuesColumns(currency)));

        return columns;
    }

    List<SpreadsheetColumn> getTotalDuesColumns(String currency) {
        return List.of(
            spreadsheetColumnForInvoiceDuesPriceExtractor(msg("export.bulk.column.total_commodity_dues", currency), id -> id.getCommodityDuesTotals().get(currency), false),
            spreadsheetColumnForInvoiceDuesPriceExtractor(msg("export.bulk.column.total_service_dues", currency), id -> id.getServiceDues().getTotals().get(currency), false),
            spreadsheetColumnForInvoiceDuesPriceExtractor(msg("export.bulk.column.total_shipping_dues", currency), id -> id.getShippingDuesTotals().get(currency), false),
            spreadsheetColumnForInvoiceDuesPriceExtractor(msg("export.bulk.column.total_dues_for_entry", currency), id -> id.getDuesTotals().get(currency), false),
            spreadsheetColumnForInvoiceDuesPriceExtractor(msg("export.bulk.column.total_shared_shipping_dues", currency), id -> id.getSharedShippingDuesTotals().get(currency), true),
            SpreadsheetColumn.ofBigDecimal(
                    msg("export.bulk.column.total_dues_for_noa", currency),
                    entry -> bigDecimalOfBlankableString(
                            SafeAccess.getOrNull(noaToDues.get(entry.getNoa()), aid -> aid.getDuesTotals().get(currency))
                    ),
                    true
            )
        );
    }

    private SpreadsheetColumn spreadsheetColumnForInvoiceDuesPriceExtractor(String header, Function<InvoiceDues, String> extractor, boolean mergeByNoa) {
        return SpreadsheetColumn.ofBigDecimal(
                header,
                entry -> bigDecimalOfBlankableString(SafeAccess.getOrNull(entryToDues.get(entry), extractor)),
                mergeByNoa
        );
    }

    private BigDecimal bigDecimalOfBlankableString(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        return new BigDecimal(value);
    }
}
