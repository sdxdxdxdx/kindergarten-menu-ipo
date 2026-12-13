package ru.dontu.menu.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class MenuExcelExporter {
    private static final String[] HEADERS = {
            "Позиция", "Блюдо", "Порция, г", "Ккал на порцию", "Порций", "Общий выход, г"
    };
    private static final int[] WIDTHS = {19, 29, 12, 16, 10, 17};
    private static final int HEADER_ROW = 5;
    private static final int FIRST_DATA_ROW = HEADER_ROW + 1;

    public byte[] export(MenuView menu) throws IOException {
        try (var workbook = new XSSFWorkbook(); var buffer = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Меню");
            var styles = new Styles(workbook);
            formatSheet(sheet);
            writeHeading(sheet, menu.summary(), styles);
            Row header = sheet.createRow(HEADER_ROW);
            header.setHeightInPoints(25);
            for (int column = 0; column < HEADERS.length; column++) {
                cell(header, column, styles.header).setCellValue(HEADERS[column]);
            }

            int rowIndex = FIRST_DATA_ROW;
            for (MenuView.Line line : menu.lines()) {
                writeLine(sheet.createRow(rowIndex), line, styles);
                rowIndex++;
            }
            writeTotals(sheet, rowIndex, styles);
            workbook.setPrintArea(0, 0, HEADERS.length - 1, 1, rowIndex);
            workbook.getCreationHelper().createFormulaEvaluator().evaluateAll();
            workbook.setForceFormulaRecalculation(true);
            workbook.write(buffer);
            return buffer.toByteArray();
        }
    }

    private static void formatSheet(Sheet sheet) {
        sheet.setDisplayGridlines(false);
        sheet.createFreezePane(0, FIRST_DATA_ROW);
        sheet.setDefaultRowHeightInPoints(19);
        for (int column = 0; column < WIDTHS.length; column++) {
            sheet.setColumnWidth(column, WIDTHS[column] * 256);
        }
        sheet.setFitToPage(true);
        sheet.setHorizontallyCenter(true);
        PrintSetup setup = sheet.getPrintSetup();
        setup.setPaperSize(PrintSetup.A4_PAPERSIZE);
        setup.setLandscape(true);
        setup.setFitWidth((short) 1);
        setup.setFitHeight((short) 1);
    }

    private static void writeHeading(Sheet sheet, MenuSummary summary, Styles styles) {
        Row title = sheet.createRow(1);
        title.setHeightInPoints(29);
        sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 5));
        cell(title, 0, styles.title).setCellValue("Меню детского сада на день");

        Row metadata = sheet.createRow(2);
        cell(metadata, 0, styles.label).setCellValue("Дата");
        cell(metadata, 1, styles.date).setCellValue(summary.date());
        cell(metadata, 2, styles.label).setCellValue("Группа");
        cell(metadata, 3, styles.text).setCellValue(summary.groupName());
        sheet.addMergedRegion(new CellRangeAddress(2, 2, 3, 5));

        Row portions = sheet.createRow(3);
        cell(portions, 0, styles.label).setCellValue("Возраст");
        cell(portions, 1, styles.text).setCellValue(summary.ageBand());
        cell(portions, 2, styles.label).setCellValue("Порций");
        cell(portions, 3, styles.number).setCellValue(summary.portions());
    }

    private static void writeLine(Row row, MenuView.Line line, Styles styles) {
        int r = row.getRowNum() + 1;
        cell(row, 0, styles.item).setCellValue(line.slot().getLabel());
        cell(row, 1, styles.item).setCellValue(line.dishName());
        cell(row, 2, styles.itemNumber).setCellValue(line.portionGrams());
        cell(row, 3, styles.itemNumber).setCellValue(line.energyKcal());
        cell(row, 4, styles.itemNumber).setCellFormula("$D$4");
        cell(row, 5, styles.itemNumber).setCellFormula("C" + r + "*E" + r);
    }

    private static void writeTotals(Sheet sheet, int index, Styles styles) {
        Row row = sheet.createRow(index);
        row.setHeightInPoints(23);
        for (int column = 0; column < HEADERS.length; column++) {
            cell(row, column, column < 2 ? styles.totalLabel : styles.totalNumber);
        }
        row.getCell(0).setCellValue("Итого за день");
        sheet.addMergedRegion(new CellRangeAddress(index, index, 0, 1));
        for (int column : new int[]{2, 3, 5}) {
            char letter = (char) ('A' + column);
            row.getCell(column).setCellFormula("SUM(" + letter + (FIRST_DATA_ROW + 1) + ":" + letter + index + ")");
        }
    }

    private static Cell cell(Row row, int column, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellStyle(style);
        return cell;
    }

    private static class Styles {
        private final CellStyle title;
        private final CellStyle text;
        private final CellStyle label;
        private final CellStyle number;
        private final CellStyle date;
        private final CellStyle header;
        private final CellStyle item;
        private final CellStyle itemNumber;
        private final CellStyle totalLabel;
        private final CellStyle totalNumber;

        Styles(Workbook workbook) {
            Font regular = font(workbook, false, 10);
            Font bold = font(workbook, true, 10);
            short baseNumber = workbook.createDataFormat().getFormat("#,##0");
            title = style(workbook, font(workbook, true, 14));
            text = style(workbook, regular);
            label = style(workbook, bold);
            number = style(workbook, regular);
            number.setAlignment(HorizontalAlignment.RIGHT);
            number.setDataFormat(baseNumber);
            date = style(workbook, regular);
            date.setAlignment(HorizontalAlignment.LEFT);
            date.setDataFormat(workbook.createDataFormat().getFormat("dd.mm.yyyy"));
            header = style(workbook, bold);
            header.setWrapText(true);
            setBand(header, IndexedColors.GREY_25_PERCENT);
            item = style(workbook, regular);
            item.setBorderBottom(BorderStyle.HAIR);
            item.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            itemNumber = workbook.createCellStyle();
            itemNumber.cloneStyleFrom(item);
            itemNumber.setAlignment(HorizontalAlignment.RIGHT);
            itemNumber.setDataFormat(baseNumber);
            totalLabel = style(workbook, bold);
            setBand(totalLabel, IndexedColors.PALE_BLUE);
            totalNumber = workbook.createCellStyle();
            totalNumber.cloneStyleFrom(totalLabel);
            totalNumber.setAlignment(HorizontalAlignment.RIGHT);
            totalNumber.setDataFormat(baseNumber);
        }

        private static Font font(Workbook workbook, boolean bold, int points) {
            Font font = workbook.createFont();
            font.setFontName("Arial");
            font.setBold(bold);
            font.setFontHeightInPoints((short) points);
            return font;
        }

        private static CellStyle style(Workbook workbook, Font font) {
            CellStyle style = workbook.createCellStyle();
            style.setFont(font);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            return style;
        }

        private static void setBand(CellStyle style, IndexedColors color) {
            style.setFillForegroundColor(color.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
    }
}
