package com.example.catalog.service;

import com.example.catalog.dto.ProductCsvRow;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PushbackInputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

@Service
public class CsvImportService {

    private final ProductService productService;

    public CsvImportService(ProductService productService) {
        this.productService = productService;
    }

    public int importProducts(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Yüklenecek bir CSV dosyası seçmelisiniz.");
        }

        int count = 0;

        try (Reader reader = newBomAwareReader(file.getInputStream());
             CSVParser parser = CSVFormat.DEFAULT
                     .builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreHeaderCase(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {

            for (CSVRecord record : parser) {
                if (isBlankRecord(record)) {
                    continue;
                }

                productService.saveProduct(ProductCsvRow.from(record));
                count++;
            }
        }

        return count;
    }

    private boolean isBlankRecord(CSVRecord record) {
        for (String value : record) {
            if (value != null && !value.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private Reader newBomAwareReader(InputStream inputStream) throws IOException {
        return new InputStreamReader(skipUtf8Bom(inputStream), StandardCharsets.UTF_8);
    }

    private InputStream skipUtf8Bom(InputStream inputStream) throws IOException {
        PushbackInputStream pushbackInputStream = new PushbackInputStream(inputStream, 3);
        byte[] bom = new byte[3];
        int read = pushbackInputStream.read(bom, 0, bom.length);

        if (read == 3
                && bom[0] == (byte) 0xEF
                && bom[1] == (byte) 0xBB
                && bom[2] == (byte) 0xBF) {
            return pushbackInputStream;
        }

        if (read > 0) {
            pushbackInputStream.unread(bom, 0, read);
        }

        return pushbackInputStream;
    }
}
