package pl.inero.seatech.export.boundary.services;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.AreaReference;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFTable;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.keycloak.representations.AccessToken;
import org.openxmlformats.schemas.spreadsheetml.x2006.main.CTTable;
import org.openxmlformats.schemas.spreadsheetml.x2006.main.CTTableColumn;
import org.openxmlformats.schemas.spreadsheetml.x2006.main.CTTableColumns;
import org.openxmlformats.schemas.spreadsheetml.x2006.main.CTTableStyleInfo;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.account.boundary.services.AccountService;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.commons.utils.ExcelUtils;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.Translation;
import pl.inero.seatech.export.boundary.controllers.dto.ExportColumn;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaCriteriaDTO;
import pl.inero.seatech.noa.boundary.services.NoaFilterService;
import pl.inero.seatech.noa.entity.*;
import pl.inero.seatech.pricecalc.boundary.services.InvoiceDuesService;
import pl.inero.seatech.pricecalc.dto.AggregateInvoiceDues;
import pl.inero.seatech.pricecalc.dto.InvoiceDues;
import pl.inero.seatech.pricecalc.dto.ProvisionPriceDTO;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static pl.inero.seatech.commons.utils.MessageUtils.getMessageOrDefault;

@Service
@RequiredArgsConstructor
public class ExportService {
    private final AppProperties appProperties;
    private final AuthContext authContext;
    private final NoaFilterService noaFilterService;
    private final InvoiceDuesService invoiceDuesService;
    private final CostTypeRepository costTypeRepository;
    private final AccountService accountService;
    private final MessageSource messageSource;

    private String msg(String key, String locale) {
        return getMessageOrDefault(key, key, locale, messageSource);
    }

    public Workbook generateNoaBulkExport(NoaCriteriaDTO filter, List<ExportColumn> selectedColumns) {
        String locale = accountService.getCurrentUserLocale();

        // Get all NoAs without pagination
        filter.setPage(0);
        filter.setPageSize(Integer.MAX_VALUE);
        List<Noa> noas = noaFilterService.list(filter);

        // Precompute useful data for all NoAs and Entries
        Map<Noa, AggregateInvoiceDues> noaToDues = new HashMap<>();
        Map<Entry, InvoiceDues> entryToDues = new HashMap<>();
        populateDuesMaps(noas, noaToDues, entryToDues);

        // Create sheets
        XSSFWorkbook workbook = new XSSFWorkbook();
        XSSFSheet dataSheet = workbook.createSheet(msg("export.bulk.data_sheet_name", locale));
        XSSFSheet detailsSheet = workbook.createSheet(msg("export.bulk.details_sheet_name", locale));
        MutableInt rowIndex = new MutableInt(0);
        CellStyle normalStyle = ExcelUtils.getNormalCellStyle(dataSheet);
        CellStyle headerStyle = ExcelUtils.getHeaderCellStyle(dataSheet);

        // Generate content
        generateContextHeader(detailsSheet, new MutableInt(0), filter, locale);
        List<SpreadsheetColumn> columns = createAggregateHeadersAndGetColumns(dataSheet, rowIndex, headerStyle, noaToDues, entryToDues, locale, selectedColumns);
        int headersRowIndex = rowIndex.getValue();
        generateColumnHeaders(dataSheet, rowIndex, columns, headerStyle, locale);
        generateRowData(dataSheet, rowIndex, noas, columns, normalStyle);
        int dataEndRowIndex = rowIndex.getValue() - 1;

        // Mark as table
        createTable(workbook, headersRowIndex, dataEndRowIndex, columns, dataSheet, locale);

        // Auto-size columns
        for (int i = 0; i <= columns.size()+1; i++) {
            dataSheet.autoSizeColumn(i, true);
        }

        return workbook;
    }

    private void createTable(XSSFWorkbook workbook, int headersRowIndex, int dataEndRowIndex, List<SpreadsheetColumn> columns, XSSFSheet dataSheet, String locale) {
        AreaReference areaRef = workbook.getCreationHelper().createAreaReference(
                new CellReference(headersRowIndex, 0),
                new CellReference(dataEndRowIndex, columns.size())
        );

        XSSFTable table = dataSheet.createTable(areaRef);
        CTTable ctTable = table.getCTTable();
        ctTable.setId(1);
        ctTable.setName(msg("export.bulk.data_sheet_name", locale));
        ctTable.setDisplayName(msg("export.bulk.data_sheet_name", locale));
        ctTable.setRef(areaRef.formatAsString());
        ctTable.setHeaderRowCount(1);

        CTTableColumns tableColumns = ctTable.getTableColumns() != null
                ? ctTable.getTableColumns()
                : ctTable.addNewTableColumns();
        tableColumns.getTableColumnList().clear();
        tableColumns.setCount(columns.size() + 1);

        CTTableColumn numberColumn = tableColumns.addNewTableColumn();
        numberColumn.setId(1);
        numberColumn.setName(msg("export.bulk.column.number", locale));
        for (int i = 0; i < columns.size(); i++) {
            CTTableColumn column = tableColumns.addNewTableColumn();
            column.setId(i + 2);
            column.setName(columns.get(i).getHeader());
        }

        ctTable.addNewAutoFilter();

        CTTableStyleInfo ctStyle = ctTable.addNewTableStyleInfo();
        ctStyle.setName("TableStyleLight21");
        ctStyle.setShowRowStripes(true);
        ctStyle.setShowColumnStripes(false);
    }

    private void generateContextHeader(XSSFSheet sheet, MutableInt rowIndex, NoaCriteriaDTO filter, String locale) {
        ArrayList<String> headers = new ArrayList<>();
        headers.add(msg("export.bulk.data_sheet_name", locale));

        if (filter.getDateFrom() != null) {
            LocalDateTime from = DateUtils.zonedToLocal(filter.getDateFrom(), appProperties.getPortTimezoneId());
            headers.add(
                    msg("export.bulk.context_header.from", locale) + " " +
                    DateUtils.formatDate(from, "yyyy-MM-dd HH:mm")
            );
        }
        if (filter.getDateTo() != null) {
            LocalDateTime to = DateUtils.zonedToLocal(filter.getDateTo(), appProperties.getPortTimezoneId());
            headers.add(
                    msg("export.bulk.context_header.to", locale) + " " +
                    DateUtils.formatDate(to, "yyyy-MM-dd HH:mm")
            );
        }
        if (StringUtils.isNotBlank(filter.getSearchString())) {
            headers.add(
                    msg("export.bulk.context_header.search", locale) +
                    " \"" + filter.getSearchString() + "\""
            );
        }
        if (filter.getStates() != null && !filter.getStates().isEmpty()) {
            headers.add(
                    msg("export.bulk.context_header.states", locale) + ": " +
                    filter.getStates().stream().map(NoaState::toString).collect(Collectors.joining(", "))
            );
        }

        headers.add(
                msg("export.bulk.context_header.author", locale) + " " +
                authContext.getJwtClaim(AccessToken.GIVEN_NAME) + " " + authContext.getJwtClaim(AccessToken.FAMILY_NAME)
        );

        LocalDateTime now = LocalDateTime.now();
        headers.add(
                msg("export.bulk.context_header.generated_on", locale) + " " +
                DateUtils.formatDate(now, "yyyy-MM-dd HH:mm")
        );

        for (String text : headers) {
            Row row = sheet.createRow(rowIndex.getAndAdd(1));
            ExcelUtils.createCell(row, 0, null, text);
            ExcelUtils.mergeRegion(sheet, row.getRowNum(), row.getRowNum(), 0, 4, false);
        }
    }

    private void generateColumnHeaders(XSSFSheet sheet, MutableInt rowIndex, List<SpreadsheetColumn> columns, CellStyle style, String locale) {
        Row headerRow = sheet.createRow(rowIndex.getAndAdd(1));
        ExcelUtils.createCell(headerRow, 0, style, msg("export.bulk.column.number", locale));

        for (int i = 0; i < columns.size(); i++) {
            ExcelUtils.createCell(headerRow, i+1, style, columns.get(i).getHeader());
        }
    }

    private void generateRowData(XSSFSheet sheet, MutableInt rowIndex, List<Noa> noas, List<SpreadsheetColumn> columns, CellStyle style) {
        int rowNum = 1;

        for (Noa noa : noas) {
            List<Entry> entries = noa.getEntries();
            for (int entry_index = 0; entry_index < entries.size(); entry_index++) {
                Entry entry = entries.get(entry_index);
                // First column is row number
                Row row = sheet.createRow(rowIndex.getAndAdd(1));
                ExcelUtils.createCell(row, 0, style, String.valueOf(rowNum++));

                for (int column_index = 0; column_index < columns.size(); column_index++) {
                    SpreadsheetColumn column = columns.get(column_index);
                    boolean lastEntryForNoa = (entry_index == entries.size() - 1);

                    if (!column.isSharedByNoa() || lastEntryForNoa) {
                        // For regular columns, insert value for each entry
                        // For "shared by Noa" columns, insert value only for the first entry of the Noa
                        ExcelUtils.createCell(row, column_index + 1, style, column.getCellValueExtractor().apply(entry));
                    }
                    else {
                        ExcelUtils.createCell(row, column_index + 1, style, null);
                    }
                }
            }
        }
    }

    private void populateDuesMaps(List<Noa> noas, Map<Noa, AggregateInvoiceDues> noaToDues, Map<Entry, InvoiceDues> entryToDues) {
        for (Noa noa : noas) {
            List<InvoiceDues> allNoaInvoiceDues = new ArrayList<>();

            for (Entry entry : noa.getEntries()) {
                InvoiceDues invoiceDues = invoiceDuesService.getInvoiceDues(entry);
                allNoaInvoiceDues.add(invoiceDues);
                entryToDues.put(entry, invoiceDues);
            }

            AggregateInvoiceDues aggregateInvoiceDues = invoiceDuesService.getAggregateInvoiceDuesByInvoiceDues(allNoaInvoiceDues, noa);
            noaToDues.put(noa, aggregateInvoiceDues);
        }
    }

    private Map<UUID, String> generateCostTypeHeaders(Collection<UUID> ids, String locale) {
        List<CostType> costTypes = costTypeRepository.findAllByBidIn(ids);

        return ids.stream().collect(Collectors.toMap(
                id -> id,
                id -> {
                    CostType ct = costTypes.stream()
                            .filter(costType -> costType.getBid().equals(id))
                            .findFirst()
                            .orElse(null);

                    if (ct == null) {
                        return "N/A";
                    }

                    Translation translation = ct.getTranslations().stream()
                            .filter(t -> t.getLocale().equals(locale))
                            .findFirst()
                            .orElse(null);

                    if (translation == null) {
                        return "N/A (" + ct.getCurrency() + ")";
                    }

                    return translation.getName() + " (" + ct.getCurrency() + ")";
                }
        ));
    }

    private List<SpreadsheetColumn> createAggregateHeadersAndGetColumns(XSSFSheet sheet, MutableInt rowIndex, CellStyle style, Map<Noa, AggregateInvoiceDues> noaToDues, Map<Entry, InvoiceDues> entryToDues, String locale, List<ExportColumn> selectedColumns) {
        Map<UUID, String> commodityDuesHeaders = generateCostTypeHeaders(
                entryToDues.values().stream()
                        .flatMap(invoiceDues -> invoiceDues.getCommodityDues().stream())
                        .flatMap(recipientDues -> recipientDues.getDues().stream())
                        .map(ProvisionPriceDTO::getBid)
                        .collect(Collectors.toSet()),
                locale
        );

        Map<UUID, String> serviceDuesHeaders = generateCostTypeHeaders(
                entryToDues.values().stream()
                        .map(InvoiceDues::getServiceDues)
                        .filter(Objects::nonNull)
                        .flatMap(recipientDues -> recipientDues.getDues().stream())
                        .map(ProvisionPriceDTO::getBid)
                        .collect(Collectors.toSet()),
                locale
        );

        Map<UUID, String> shippingDuesHeaders = generateCostTypeHeaders(
                entryToDues.values().stream()
                        .flatMap(id -> id.getShippingDues().stream())
                        .map(ProvisionPriceDTO::getBid)
                        .collect(Collectors.toSet()),
                locale
        );

        Map<UUID, String> sharedShippingDuesHeaders = generateCostTypeHeaders(
                entryToDues.values().stream()
                        .flatMap(id -> id.getSharedShippingDues().stream())
                        .map(ProvisionPriceDTO::getBid)
                        .collect(Collectors.toSet()),
                locale
        );

        // Pairs: (Section name, List of columns in section)
        NoaBulkExportColumnDefinitionsGenerator columnsGenerator = new NoaBulkExportColumnDefinitionsGenerator(entryToDues, noaToDues, locale, messageSource, selectedColumns);

        List<Pair<String, List<SpreadsheetColumn>>> aggregateSections = new ArrayList<>();
        aggregateSections.add(Pair.of(msg("export.bulk.section.entry", locale), columnsGenerator.getEntryColumns()));
        aggregateSections.add(Pair.of(msg("export.bulk.section.vessel", locale), columnsGenerator.getShipColumns()));
        aggregateSections.add(Pair.of(msg("export.bulk.section.noa", locale), columnsGenerator.getNoaColumns()));

        if (selectedColumns.contains(ExportColumn.COMMODITIES)) {
            aggregateSections.add(Pair.of(msg("export.bulk.section.commodity_dues", locale), columnsGenerator.getCommoditiesColumns(commodityDuesHeaders)));
        }
        if (selectedColumns.contains(ExportColumn.SERVICES)) {
            aggregateSections.add(Pair.of(msg("export.bulk.section.service_dues", locale), columnsGenerator.getServicesColumns(serviceDuesHeaders)));
        }
        if (selectedColumns.contains(ExportColumn.SHIPPING)) {
            aggregateSections.add(Pair.of(msg("export.bulk.section.shipping_dues", locale), columnsGenerator.getShippingColumns(shippingDuesHeaders, sharedShippingDuesHeaders)));
        }
        if (selectedColumns.contains(ExportColumn.TOTALS)) {
            aggregateSections.add(Pair.of(msg("export.bulk.section.totals", locale), columnsGenerator.getTotalDuesColumns()));
        }

        List<SpreadsheetColumn> allColumns = new ArrayList<>();

        // Insert section headers (wide merged cells)
        Row row = sheet.createRow(rowIndex.getAndAdd(1));
        int rowNum = row.getRowNum();

        int colFrom;
        int colTo = 0;

        for (Pair<String, List<SpreadsheetColumn>> section : aggregateSections) {
            String sectionName = section.getLeft();
            List<SpreadsheetColumn> sectionColumns = section.getRight();

            if (sectionColumns.isEmpty()) {
                // skip empty
                continue;
            }

            allColumns.addAll(sectionColumns);

            colFrom = colTo + 1;
            colTo += sectionColumns.size();

            ExcelUtils.createCell(row, colFrom, style, sectionName);
            ExcelUtils.mergeRegion(sheet, rowNum, rowNum, colFrom, colTo, true);
        }

        return allColumns;
    }
}
