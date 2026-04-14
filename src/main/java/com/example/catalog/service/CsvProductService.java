package com.example.catalog.service;

import com.example.catalog.dto.ProductCsvRow;
import com.example.catalog.entity.Category;
import com.example.catalog.entity.Product;
import com.example.catalog.entity.ProductImage;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PushbackInputStream;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

@Service
@Profile("csv")
public class CsvProductService implements ProductService {

    private final Path csvFilePath;

    public CsvProductService(@Value("${app.catalog.csv-file-path:data/catalog-products.csv}") String csvFilePath) {
        this.csvFilePath = Paths.get(csvFilePath);
    }

    @Override
    public synchronized List<Product> getAllActiveProducts() {
        List<Product> products = new ArrayList<>(readAllProducts());
        Collections.reverse(products);
        return products;
    }

    @Override
    public synchronized List<Product> search(String keyword) {
        String normalizedKeyword = normalizeText(keyword);
        List<Product> products = getAllActiveProducts();
        if (normalizedKeyword == null) {
            return products;
        }

        String lookup = normalizedKeyword.toLowerCase(Locale.ROOT);
        List<Product> filtered = new ArrayList<>();
        for (Product product : products) {
            if (contains(product.getName(), lookup)
                    || contains(product.getSku(), lookup)
                    || contains(product.getBrand(), lookup)
                    || contains(product.getCategory() == null ? null : product.getCategory().getName(), lookup)) {
                filtered.add(product);
            }
        }
        return filtered;
    }

    @Override
    public synchronized Product getBySku(String sku) {
        String normalizedSku = requireText(sku, "SKU");
        return readAllProducts().stream()
                .filter(product -> normalizedSku.equalsIgnoreCase(product.getSku()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Ürün bulunamadı: " + normalizedSku));
    }

    @Override
    public Product saveProduct(ProductCsvRow row) {
        return saveProduct(
                row.sku(),
                row.name(),
                row.price(),
                row.category(),
                row.brand(),
                row.material(),
                row.color(),
                row.shortDescription(),
                row.longDescription(),
                row.images()
        );
    }

    @Override
    public synchronized Product saveProduct(String sku,
                                            String name,
                                            BigDecimal price,
                                            String categoryName,
                                            String brand,
                                            String material,
                                            String color,
                                            String shortDescription,
                                            String longDescription,
                                            String imageUrls) {
        String normalizedSku = requireText(sku, "SKU");
        ProductCsvRow newRow = new ProductCsvRow(
                normalizedSku,
                requireText(name, "Ürün adı"),
                normalizePrice(price),
                normalizeText(categoryName) == null ? "Genel" : normalizeText(categoryName),
                normalizeText(brand),
                normalizeText(material),
                normalizeText(color),
                normalizeText(shortDescription),
                normalizeText(longDescription),
                normalizeImages(imageUrls)
        );

        List<ProductCsvRow> rows = readAllRows();
        boolean updated = false;
        for (int i = 0; i < rows.size(); i++) {
            if (normalizedSku.equalsIgnoreCase(rows.get(i).sku())) {
                rows.set(i, newRow);
                updated = true;
                break;
            }
        }
        if (!updated) {
            rows.add(newRow);
        }

        writeRows(rows);
        return getBySku(normalizedSku);
    }

    private List<Product> readAllProducts() {
        List<ProductCsvRow> rows = readAllRows();
        List<Product> products = new ArrayList<>();
        long sequence = 1L;

        for (ProductCsvRow row : rows) {
            products.add(toProduct(row, sequence++));
        }

        return products;
    }

    private List<ProductCsvRow> readAllRows() {
        ensureCsvFileExists();

        try (Reader reader = newBomAwareReader(csvFilePath);
             CSVParser parser = CSVFormat.DEFAULT
                     .builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreHeaderCase(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {

            List<ProductCsvRow> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                if (isBlankRecord(record)) {
                    continue;
                }
                rows.add(ProductCsvRow.from(record));
            }
            return rows;
        } catch (IOException e) {
            throw new IllegalStateException("CSV dosyası okunamadı: " + csvFilePath, e);
        }
    }

    private void writeRows(List<ProductCsvRow> rows) {
        ensureCsvFileExists();

        try (Writer writer = Files.newBufferedWriter(csvFilePath, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');

            try (CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT
                    .builder()
                    .setHeader(
                            ProductCsvRow.SKU,
                            ProductCsvRow.NAME,
                            ProductCsvRow.PRICE,
                            ProductCsvRow.CATEGORY,
                            ProductCsvRow.BRAND,
                            ProductCsvRow.MATERIAL,
                            ProductCsvRow.COLOR,
                            ProductCsvRow.SHORT_DESCRIPTION,
                            ProductCsvRow.LONG_DESCRIPTION,
                            ProductCsvRow.IMAGES
                    )
                    .build())) {

                for (ProductCsvRow row : rows) {
                    printer.printRecord(
                            row.sku(),
                            row.name(),
                            row.price(),
                            nullToEmpty(row.category()),
                            nullToEmpty(row.brand()),
                            nullToEmpty(row.material()),
                            nullToEmpty(row.color()),
                            nullToEmpty(row.shortDescription()),
                            nullToEmpty(row.longDescription()),
                            nullToEmpty(row.images())
                    );
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("CSV dosyası yazılamadı: " + csvFilePath, e);
        }
    }

    private Product toProduct(ProductCsvRow row, long sequence) {
        Product product = new Product();
        product.setId(sequence);
        product.setSku(row.sku());
        product.setName(row.name());
        product.setPrice(row.price());
        product.setBrand(row.brand());
        product.setMaterial(row.material());
        product.setColor(row.color());
        product.setShortDescription(row.shortDescription());
        product.setLongDescription(row.longDescription());
        product.setActive(true);

        Category category = new Category();
        category.setId(sequence);
        String categoryName = normalizeText(row.category());
        category.setName(categoryName == null ? "Genel" : categoryName);
        product.setCategory(category);

        String images = normalizeText(row.images());
        if (images != null) {
            String[] urls = images.split("\\s*,\\s*");
            int displayOrder = 1;
            for (String url : urls) {
                String normalizedUrl = normalizeText(url);
                if (normalizedUrl != null) {
                    ProductImage image = new ProductImage();
                    image.setId((long) displayOrder);
                    image.setImageUrl(normalizedUrl);
                    image.setDisplayOrder(displayOrder++);
                    product.addImage(image);
                }
            }
        }

        return product;
    }

    private void ensureCsvFileExists() {
        try {
            Path parent = csvFilePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            if (!Files.exists(csvFilePath)) {
                try (Writer writer = Files.newBufferedWriter(csvFilePath, StandardCharsets.UTF_8)) {
                    writer.write('\uFEFF');

                    try (CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT
                            .builder()
                            .setHeader(
                                    ProductCsvRow.SKU,
                                    ProductCsvRow.NAME,
                                    ProductCsvRow.PRICE,
                                    ProductCsvRow.CATEGORY,
                                    ProductCsvRow.BRAND,
                                    ProductCsvRow.MATERIAL,
                                    ProductCsvRow.COLOR,
                                    ProductCsvRow.SHORT_DESCRIPTION,
                                    ProductCsvRow.LONG_DESCRIPTION,
                                    ProductCsvRow.IMAGES
                            )
                            .build())) {
                        printer.flush();
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("CSV dosyası oluşturulamadı: " + csvFilePath, e);
        }
    }

    private boolean isBlankRecord(CSVRecord record) {
        for (String value : record) {
            if (value != null && !value.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private BigDecimal normalizePrice(BigDecimal price) {
        if (price == null) {
            throw new IllegalArgumentException("Fiyat boş olamaz.");
        }
        if (price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Fiyat negatif olamaz.");
        }
        return price;
    }

    private String requireText(String value, String fieldName) {
        String normalizedValue = normalizeText(value);
        if (normalizedValue == null) {
            throw new IllegalArgumentException(fieldName + " boş olamaz.");
        }
        return normalizedValue;
    }

    private String normalizeImages(String value) {
        String normalizedValue = normalizeText(value);
        return normalizedValue == null ? "" : normalizedValue;
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String normalizedValue = value.trim();
        return normalizedValue.isEmpty() ? null : normalizedValue;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private Reader newBomAwareReader(Path path) throws IOException {
        return new InputStreamReader(skipUtf8Bom(Files.newInputStream(path)), StandardCharsets.UTF_8);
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
