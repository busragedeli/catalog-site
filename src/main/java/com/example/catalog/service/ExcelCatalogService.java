package com.example.catalog.service;

import com.example.catalog.dto.ProductCsvRow;
import com.example.catalog.entity.Product;
import com.example.catalog.entity.ProductImage;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class ExcelCatalogService {

    private static final String SHEET_NAME = "Products";

    private final ProductService productService;

    public ExcelCatalogService(ProductService productService) {
        this.productService = productService;
    }

    public int importProducts(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Yüklenecek bir Excel dosyası seçmelisiniz.");
        }

        int count = 0;
        DataFormatter dataFormatter = new DataFormatter(Locale.US);

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            Sheet sheet = workbook.getSheet(SHEET_NAME);
            if (sheet == null) {
                sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            }
            if (sheet == null) {
                throw new IllegalArgumentException("Excel içinde okunacak sayfa bulunamadı.");
            }

            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) {
                throw new IllegalArgumentException("Excel başlık satırı bulunamadı.");
            }

            List<String> headers = readHeaders(headerRow, dataFormatter);

            for (int rowIndex = sheet.getFirstRowNum() + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isBlankRow(row, dataFormatter)) {
                    continue;
                }

                productService.saveProduct(toProductRow(headers, row, dataFormatter, rowIndex + 1));
                count++;
            }
        }

        return count;
    }

    public byte[] createTemplateWorkbook() throws IOException {
        List<ProductCsvRow> rows = List.of(new ProductCsvRow(
                "BRD-001",
                "6'lı Cam Su Bardağı Seti",
                new BigDecimal("249.90"),
                "Bardak",
                "Evora",
                "Cam",
                "Şeffaf",
                "Günlük kullanıma uygun 6'lı bardak seti",
                "Kafe restoran ve ev kullanımı için uygun",
                "/uploads/products/brd-001/brd-001-20260409120000-1.jpg,/uploads/products/brd-001/brd-001-20260409120000-2.jpg"
        ));
        return createWorkbook(rows);
    }

    public byte[] exportProductsWorkbook() throws IOException {
        List<ProductCsvRow> rows = new ArrayList<>();
        for (Product product : productService.getAllActiveProducts()) {
            rows.add(new ProductCsvRow(
                    product.getSku(),
                    product.getName(),
                    product.getPrice(),
                    product.getCategory() == null ? null : product.getCategory().getName(),
                    product.getBrand(),
                    product.getMaterial(),
                    product.getColor(),
                    product.getShortDescription(),
                    product.getLongDescription(),
                    joinImages(product.getImages())
            ));
        }
        return createWorkbook(rows);
    }

    private byte[] createWorkbook(List<ProductCsvRow> rows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet(SHEET_NAME);
            CellStyle headerStyle = createHeaderStyle(workbook);
            createHeaderRow(sheet, headerStyle);

            int rowIndex = 1;
            for (ProductCsvRow rowData : rows) {
                Row row = sheet.createRow(rowIndex++);
                writeCell(row, 0, rowData.sku());
                writeCell(row, 1, rowData.name());
                writeCell(row, 2, rowData.price() == null ? "" : rowData.price().toPlainString());
                writeCell(row, 3, rowData.category());
                writeCell(row, 4, rowData.brand());
                writeCell(row, 5, rowData.material());
                writeCell(row, 6, rowData.color());
                writeCell(row, 7, rowData.shortDescription());
                writeCell(row, 8, rowData.longDescription());
                writeCell(row, 9, rowData.images());
            }

            for (int i = 0; i < 10; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private void createHeaderRow(Sheet sheet, CellStyle headerStyle) {
        Row headerRow = sheet.createRow(0);
        writeHeaderCell(headerRow, 0, ProductCsvRow.SKU, headerStyle);
        writeHeaderCell(headerRow, 1, ProductCsvRow.NAME, headerStyle);
        writeHeaderCell(headerRow, 2, ProductCsvRow.PRICE, headerStyle);
        writeHeaderCell(headerRow, 3, ProductCsvRow.CATEGORY, headerStyle);
        writeHeaderCell(headerRow, 4, ProductCsvRow.BRAND, headerStyle);
        writeHeaderCell(headerRow, 5, ProductCsvRow.MATERIAL, headerStyle);
        writeHeaderCell(headerRow, 6, ProductCsvRow.COLOR, headerStyle);
        writeHeaderCell(headerRow, 7, ProductCsvRow.SHORT_DESCRIPTION, headerStyle);
        writeHeaderCell(headerRow, 8, ProductCsvRow.LONG_DESCRIPTION, headerStyle);
        writeHeaderCell(headerRow, 9, ProductCsvRow.IMAGES, headerStyle);
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private void writeHeaderCell(Row row, int columnIndex, String value, CellStyle style) {
        Cell cell = row.createCell(columnIndex);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void writeCell(Row row, int columnIndex, String value) {
        row.createCell(columnIndex).setCellValue(value == null ? "" : value);
    }

    private List<String> readHeaders(Row headerRow, DataFormatter dataFormatter) {
        List<String> headers = new ArrayList<>();
        for (int cellIndex = 0; cellIndex < 10; cellIndex++) {
            headers.add(readCell(headerRow.getCell(cellIndex), dataFormatter));
        }
        return headers;
    }

    private ProductCsvRow toProductRow(List<String> headers, Row row, DataFormatter dataFormatter, int excelRowNumber) {
        String sku = readRequiredCell(headers, row, dataFormatter, ProductCsvRow.SKU, excelRowNumber);
        String name = readRequiredCell(headers, row, dataFormatter, ProductCsvRow.NAME, excelRowNumber);
        String priceText = readRequiredCell(headers, row, dataFormatter, ProductCsvRow.PRICE, excelRowNumber);

        try {
            return new ProductCsvRow(
                    sku,
                    name,
                    new BigDecimal(priceText.replace(",", ".")),
                    readOptionalCell(headers, row, dataFormatter, ProductCsvRow.CATEGORY),
                    readOptionalCell(headers, row, dataFormatter, ProductCsvRow.BRAND),
                    readOptionalCell(headers, row, dataFormatter, ProductCsvRow.MATERIAL),
                    readOptionalCell(headers, row, dataFormatter, ProductCsvRow.COLOR),
                    readOptionalCell(headers, row, dataFormatter, ProductCsvRow.SHORT_DESCRIPTION),
                    readOptionalCell(headers, row, dataFormatter, ProductCsvRow.LONG_DESCRIPTION),
                    readOptionalCell(headers, row, dataFormatter, ProductCsvRow.IMAGES)
            );
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Excel satırı " + excelRowNumber + " için PRICE değeri geçersiz: " + priceText, e);
        }
    }

    private String readRequiredCell(List<String> headers, Row row, DataFormatter dataFormatter, String headerName, int excelRowNumber) {
        String value = readOptionalCell(headers, row, dataFormatter, headerName);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Excel satırı " + excelRowNumber + " için zorunlu alan boş: " + headerName);
        }
        return value;
    }

    private String readOptionalCell(List<String> headers, Row row, DataFormatter dataFormatter, String headerName) {
        int index = headers.indexOf(headerName);
        if (index < 0) {
            throw new IllegalArgumentException("Excel içinde eksik kolon: " + headerName);
        }
        String value = readCell(row.getCell(index), dataFormatter);
        return value.isBlank() ? null : value;
    }

    private String readCell(Cell cell, DataFormatter dataFormatter) {
        return cell == null ? "" : dataFormatter.formatCellValue(cell).trim();
    }

    private boolean isBlankRow(Row row, DataFormatter dataFormatter) {
        for (int cellIndex = 0; cellIndex < 10; cellIndex++) {
            if (!readCell(row.getCell(cellIndex), dataFormatter).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String joinImages(List<ProductImage> images) {
        List<String> urls = new ArrayList<>();
        for (ProductImage image : images) {
            if (image.getImageUrl() != null && !image.getImageUrl().isBlank()) {
                urls.add(image.getImageUrl());
            }
        }
        return String.join(",", urls);
    }
}
