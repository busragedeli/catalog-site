package com.example.catalog.dto;

import org.apache.commons.csv.CSVRecord;

import java.math.BigDecimal;

public record ProductCsvRow(
        String sku,
        String name,
        BigDecimal price,
        String category,
        String brand,
        String material,
        String color,
        String shortDescription,
        String longDescription,
        String images
) {
    public static final String SKU = "SKU";
    public static final String NAME = "NAME";
    public static final String PRICE = "PRICE";
    public static final String CATEGORY = "CATEGORY";
    public static final String BRAND = "BRAND";
    public static final String MATERIAL = "MATERIAL";
    public static final String COLOR = "COLOR";
    public static final String SHORT_DESCRIPTION = "SHORT_DESCRIPTION";
    public static final String LONG_DESCRIPTION = "LONG_DESCRIPTION";
    public static final String IMAGES = "IMAGES";

    public static ProductCsvRow from(CSVRecord record) {
        try {
            return new ProductCsvRow(
                    read(record, SKU),
                    read(record, NAME),
                    new BigDecimal(read(record, PRICE).replace(",", ".")),
                    read(record, CATEGORY),
                    read(record, BRAND),
                    read(record, MATERIAL),
                    read(record, COLOR),
                    read(record, SHORT_DESCRIPTION),
                    read(record, LONG_DESCRIPTION),
                    read(record, IMAGES)
            );
        } catch (Exception e) {
            throw new IllegalArgumentException("Geçersiz CSV satırı (" + record.getRecordNumber() + "): " + e.getMessage(), e);
        }
    }

    private static String read(CSVRecord record, String header) {
        if (!record.isMapped(header)) {
            throw new IllegalArgumentException("Eksik kolon: " + header);
        }
        return record.get(header).trim();
    }
}
