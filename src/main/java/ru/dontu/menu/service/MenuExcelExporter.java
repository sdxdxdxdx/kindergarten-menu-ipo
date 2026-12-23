package ru.dontu.menu.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import ru.dontu.menu.model.Dish;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class MenuExcelExporter {
    private static final int TABLE_HEADER = 4;

    public byte[] dishList(List<Dish> dishes) throws IOException {
        String[] headers = {"Блюдо", "Код позиции", "Выход порции, г", "Ккал на порцию"};
        try (var workbook = new XSSFWorkbook()) {
            Sheet sheet = start(workbook, "Блюда", new int[]{39, 22, 20, 20});
            var style = new Styles(workbook);
            mergeText(sheet, sheet.createRow(0), 0, 3, style.title, "Блюда для выбранной позиции меню");
            for (int i = 1; i < TABLE_HEADER; i++) {
                sheet.createRow(i).setHeightInPoints(5);
            }
            writeHeader(sheet, headers, style);
            int index = TABLE_HEADER + 1;
            for (Dish dish : dishes) {
                Row row = sheet.createRow(index++);
                text(row, 0, style.item, dish.getName());
                text(row, 1, style.item, dish.getSlot().name());
                number(row, 2, style.itemNumber, dish.getPortionGrams());
                number(row, 3, style.itemNumber, dish.getEnergyKcal());
            }
            if (dishes.isEmpty()) {
                mergeText(sheet, sheet.createRow(index++), 0, 3, style.item, "Для позиции нет записей.");
            }
            return finish(workbook, headers.length, index - 1);
        }
    }

    public byte[] dailyMenu(MenuView menu) throws IOException {
        String[] headers = {"Приём пищи", "Позиция", "Блюдо", "Выход порции, г", "Ккал на порцию", "Выход на группу, г"};
        try (var workbook = new XSSFWorkbook()) {
            Sheet sheet = start(workbook, "Меню", new int[]{16, 20, 30, 17, 17, 21});
            var style = new Styles(workbook);
            writeMenuHeading(sheet, menu.summary(), headers.length, style, "Меню группы на день");
            writeHeader(sheet, headers, style);
            int index = TABLE_HEADER + 1;
            List<Integer> subtotals = new ArrayList<>();
            for (var meal : menu.byMeal().entrySet()) {
                int first = index + 1;
                for (MenuView.Line line : meal.getValue()) {
                    Row row = sheet.createRow(index++);
                    text(row, 0, style.item, line.mealName());
                    text(row, 1, style.item, line.slotLabel());
                    text(row, 2, style.item, line.dishName());
                    number(row, 3, style.itemNumber, line.portionGrams());
                    number(row, 4, style.itemNumber, line.energyKcal());
                    formula(row, 5, style.itemNumber, "D" + index + "*$F$3");
                }
                Row subtotal = sheet.createRow(index++);
                mergeText(sheet, subtotal, 0, 2, style.totalLabel, "Итого: " + meal.getKey().toLowerCase(Locale.ROOT));
                for (int column = 3; column < headers.length; column++) {
                    char letter = (char) ('A' + column);
                    formula(subtotal, column, style.totalNumber, "SUM(" + letter + first + ":" + letter + (index - 1) + ")");
                }
                subtotals.add(index);
            }
            Row total = sheet.createRow(index);
            mergeText(sheet, total, 0, 2, style.totalLabel, "Итого за день");
            for (int column = 3; column < headers.length; column++) {
                final char letter = (char) ('A' + column);
                String cells = subtotals.stream().map(row -> String.valueOf(letter) + row).collect(Collectors.joining(","));
                formula(total, column, style.totalNumber, cells.isEmpty() ? "0" : "SUM(" + cells + ")");
            }
            return finish(workbook, headers.length, index);
        }
    }

    public byte[] preparationPlan(MenuView menu) throws IOException {
        String[] headers = {"Приём пищи", "Блюд", "Порций каждого блюда", "Порций всего", "Выход на группу, г", "Выход, кг"};
        try (var workbook = new XSSFWorkbook()) {
            Sheet sheet = start(workbook, "План", new int[]{24, 17, 22, 17, 22, 15});
            var style = new Styles(workbook);
            writeMenuHeading(sheet, menu.summary(), headers.length, style, "План приготовления");
            writeHeader(sheet, headers, style);
            int index = TABLE_HEADER + 1;
            int first = index + 1;
            for (var meal : menu.byMeal().entrySet()) {
                List<MenuView.Line> lines = meal.getValue();
                long singlePortionGrams = lines.stream().mapToLong(MenuView.Line::portionGrams).sum();
                Row row = sheet.createRow(index++);
                text(row, 0, style.item, meal.getKey());
                number(row, 1, style.itemNumber, lines.size());
                formula(row, 2, style.itemNumber, "$F$3");
                formula(row, 3, style.itemNumber, "B" + index + "*C" + index);
                formula(row, 4, style.itemNumber, singlePortionGrams + "*C" + index);
                formula(row, 5, style.decimal, "E" + index + "/1000");
            }
            Row total = sheet.createRow(index);
            text(total, 0, style.totalLabel, "Итого за день");
            cell(total, 2, style.totalNumber);
            for (int column : new int[]{1, 3, 4}) {
                char letter = (char) ('A' + column);
                String expression = index >= first ? "SUM(" + letter + first + ":" + letter + index + ")" : "0";
                formula(total, column, style.totalNumber, expression);
            }
            formula(total, 5, style.totalDecimal, "E" + (index + 1) + "/1000");
            return finish(workbook, headers.length, index);
        }
    }

    private static Sheet start(Workbook workbook, String sheetName, int[] widths) {
        Sheet sheet = workbook.createSheet(sheetName);
        sheet.setDisplayGridlines(false);
        sheet.setDefaultRowHeightInPoints(21);
        sheet.createFreezePane(0, TABLE_HEADER + 1);
        for (int i = 0; i < widths.length; i++) {
            sheet.setColumnWidth(i, widths[i] * 256);
        }
        sheet.setFitToPage(true);
        sheet.setHorizontallyCenter(true);
        var print = sheet.getPrintSetup();
        print.setPaperSize(PrintSetup.A4_PAPERSIZE);
        print.setLandscape(true);
        print.setFitWidth((short) 1);
        print.setFitHeight((short) 1);
        return sheet;
    }

    private static void writeMenuHeading(Sheet sheet, MenuSummary menu, int columns, Styles style, String title) {
        mergeText(sheet, sheet.createRow(0), 0, columns - 1, style.title, title);
        Row group = sheet.createRow(1);
        text(group, 0, style.label, "Группа");
        mergeText(sheet, group, 1, 4, style.item, menu.groupName() + " (" + menu.ageBand() + ")");
        Row date = sheet.createRow(2);
        text(date, 0, style.label, "Дата");
        cell(date, 1, style.date).setCellValue(menu.date());
        text(date, 4, style.label, "Детей / порций");
        number(date, 5, style.itemNumber, menu.portions());
        sheet.createRow(3).setHeightInPoints(6);
    }

    private static void writeHeader(Sheet sheet, String[] headers, Styles style) {
        Row row = sheet.createRow(TABLE_HEADER);
        row.setHeightInPoints(35);
        for (int i = 0; i < headers.length; i++) {
            text(row, i, style.header, headers[i]);
        }
        sheet.setRepeatingRows(new CellRangeAddress(TABLE_HEADER, TABLE_HEADER, -1, -1));
    }

    private static byte[] finish(Workbook workbook, int columns, int lastRow) throws IOException {
        workbook.setPrintArea(0, 0, columns - 1, 0, lastRow);
        workbook.getCreationHelper().createFormulaEvaluator().evaluateAll();
        workbook.setForceFormulaRecalculation(true);
        try (var buffer = new ByteArrayOutputStream()) {
            workbook.write(buffer);
            return buffer.toByteArray();
        }
    }

    private static void mergeText(Sheet sheet, Row row, int first, int last, CellStyle style, String value) {
        for (int i = first; i <= last; i++) {
            cell(row, i, style);
        }
        row.getCell(first).setCellValue(value);
        sheet.addMergedRegion(new CellRangeAddress(row.getRowNum(), row.getRowNum(), first, last));
        if (row.getRowNum() == 0) {
            row.setHeightInPoints(31);
        }
    }

    private static Cell cell(Row row, int column, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellStyle(style);
        return cell;
    }

    private static void text(Row row, int col, CellStyle style, String value) {
        cell(row, col, style).setCellValue(value);
    }

    private static void number(Row row, int col, CellStyle style, long value) {
        cell(row, col, style).setCellValue(value);
    }

    private static void formula(Row row, int col, CellStyle style, String formula) {
        cell(row, col, style).setCellFormula(formula);
    }

    private static class Styles {
        final CellStyle title, label, date, header, item, itemNumber, decimal, totalLabel, totalNumber, totalDecimal;

        Styles(Workbook workbook) {
            Font regular = workbook.createFont();
            regular.setFontName("Arial");
            regular.setFontHeightInPoints((short) 12);
            var formats = workbook.createDataFormat();
            short integer = formats.getFormat("#,##0");
            short kilograms = formats.getFormat("#,##0.000");
            title = style(workbook, regular);
            label = style(workbook, regular);
            date = style(workbook, regular);
            date.setDataFormat(formats.getFormat("dd.mm.yyyy"));
            date.setAlignment(HorizontalAlignment.LEFT);
            header = style(workbook, regular);
            header.setWrapText(true);
            header.setBorderBottom(BorderStyle.THIN);
            item = style(workbook, regular);
            item.setBorderBottom(BorderStyle.HAIR);
            item.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            itemNumber = numeric(workbook, item, integer);
            decimal = numeric(workbook, item, kilograms);
            totalLabel = style(workbook, regular);
            totalLabel.setBorderTop(BorderStyle.THIN);
            totalNumber = numeric(workbook, totalLabel, integer);
            totalDecimal = numeric(workbook, totalLabel, kilograms);
        }

        private static CellStyle style(Workbook workbook, Font font) {
            CellStyle style = workbook.createCellStyle();
            style.setFont(font);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            return style;
        }

        private static CellStyle numeric(Workbook workbook, CellStyle source, short numberFormat) {
            CellStyle style = workbook.createCellStyle();
            style.cloneStyleFrom(source);
            style.setAlignment(HorizontalAlignment.RIGHT);
            style.setDataFormat(numberFormat);
            return style;
        }

    }
}
