package pl.inero.seatech.commons.utils;

import lombok.extern.java.Log;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.RegionUtil;
import org.apache.poi.xssf.usermodel.XSSFSheet;

@Log
public class ExcelUtils {

    private static CellStyle getBaseCellStyle(XSSFSheet sheet) {
        CellStyle cellStyle = sheet.getWorkbook().createCellStyle();
        cellStyle.setAlignment(HorizontalAlignment.CENTER);
        cellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        cellStyle.setBorderBottom(BorderStyle.THIN);
        cellStyle.setBorderTop(BorderStyle.THIN);
        cellStyle.setBorderRight(BorderStyle.THIN);
        cellStyle.setBorderLeft(BorderStyle.THIN);
        cellStyle.setDataFormat(sheet.getWorkbook().createDataFormat().getFormat("0.00"));

        return cellStyle;
    }

    public static CellStyle getNormalCellStyle(XSSFSheet sheet) {
        CellStyle cellStyle = getBaseCellStyle(sheet);
        Font font = sheet.getWorkbook().createFont();
        font.setFontHeightInPoints((short) 11);
        font.setFontName("Arial");
        cellStyle.setFont(font);
        return cellStyle;
    }

    public static CellStyle getHeaderCellStyle(XSSFSheet sheet) {
        CellStyle cellStyle = getBaseCellStyle(sheet);
        Font font = sheet.getWorkbook().createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        font.setFontName("Arial");
        cellStyle.setFont(font);
        return cellStyle;
    }

    public static void mergeRegion(XSSFSheet sheet, int firstRow, int lastRow, int firstCol, int lastCol, boolean border) {
        if (lastRow <= firstRow && lastCol <= firstCol) {
            // An exception is thrown if we try to merge a single cell
            return;
        }

        CellRangeAddress range = new CellRangeAddress(firstRow, lastRow, firstCol, lastCol);
        sheet.addMergedRegion(range);
        if (border) {
            RegionUtil.setBorderTop(BorderStyle.THIN, range, sheet);
            RegionUtil.setBorderBottom(BorderStyle.THIN, range, sheet);
            RegionUtil.setBorderLeft(BorderStyle.THIN, range, sheet);
            RegionUtil.setBorderRight(BorderStyle.THIN, range, sheet);
        }
    }

    public static void createCell(Row row, int cellIndex, CellStyle cellStyle, Object value) {
        Cell cell = row.createCell(cellIndex);
        cell.setCellStyle(cellStyle);

        switch (value) {
            case null -> {}
            case String s -> cell.setCellValue(s);
            case Double n -> cell.setCellValue(n);
            default -> log.warning("Unsupported cell value type: " + value.getClass().getName());
        }
    }
}
