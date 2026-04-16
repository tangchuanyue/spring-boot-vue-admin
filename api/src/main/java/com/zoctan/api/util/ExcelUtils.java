package com.zoctan.api.util;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.URLEncoder;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ExcelUtils {

    public static <T> void exportExcel(HttpServletResponse response, String fileName, String[] headers, String[] columns, List<T> dataList, Class<T> clazz) throws IOException {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Sheet1");

        CellStyle headerStyle = workbook.createCellStyle();
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerStyle.setFont(headerFont);

        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
            sheet.setColumnWidth(i, 20 * 256);
        }

        CellStyle dataStyle = workbook.createCellStyle();
        dataStyle.setAlignment(HorizontalAlignment.CENTER);

        for (int i = 0; i < dataList.size(); i++) {
            Row dataRow = sheet.createRow(i + 1);
            T item = dataList.get(i);
            for (int j = 0; j < columns.length; j++) {
                Cell cell = dataRow.createCell(j);
                cell.setCellStyle(dataStyle);
                try {
                    Field field = clazz.getDeclaredField(columns[j]);
                    field.setAccessible(true);
                    Object value = field.get(item);
                    if (value != null) {
                        if (value instanceof Timestamp) {
                            cell.setCellValue(value.toString());
                        } else {
                            cell.setCellValue(value.toString());
                        }
                    } else {
                        cell.setCellValue("");
                    }
                } catch (Exception e) {
                    cell.setCellValue("");
                }
            }
        }

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(fileName, "UTF-8") + ".xlsx");

        OutputStream outputStream = response.getOutputStream();
        workbook.write(outputStream);
        workbook.close();
        outputStream.flush();
        outputStream.close();
    }

    public static <T> List<T> importExcel(InputStream inputStream, String[] columns, Class<T> clazz) throws Exception {
        List<T> resultList = new ArrayList<>();
        Workbook workbook = new XSSFWorkbook(inputStream);
        Sheet sheet = workbook.getSheetAt(0);

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            T item = clazz.getDeclaredConstructor().newInstance();
            boolean hasData = false;
            for (int j = 0; j < columns.length; j++) {
                Cell cell = row.getCell(j);
                String cellValue = getCellValue(cell);
                if (cellValue != null && !cellValue.trim().isEmpty()) {
                    hasData = true;
                }
                try {
                    Field field = clazz.getDeclaredField(columns[j]);
                    field.setAccessible(true);
                    if (field.getType() == Long.class) {
                        if (cellValue != null && !cellValue.isEmpty()) {
                            field.set(item, Long.parseLong(cellValue));
                        }
                    } else {
                        field.set(item, cellValue);
                    }
                } catch (Exception ignored) {
                }
            }
            if (hasData) {
                resultList.add(item);
            }
        }
        workbook.close();
        return resultList;
    }

    private static String getCellValue(Cell cell) {
        if (cell == null) {
            return "";
        }
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    return String.valueOf((long) cell.getNumericCellValue());
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }
}
