package com.example.catalog.service;

import com.example.catalog.dto.ProductCsvRow;
import com.example.catalog.entity.Category;
import com.example.catalog.entity.Product;
import com.example.catalog.entity.ProductImage;
import com.example.catalog.repository.CategoryRepository;
import com.example.catalog.repository.ProductRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Profile("mysql")
@Transactional(readOnly = true)
public class JpaProductService implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public JpaProductService(ProductRepository productRepository,
                             CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    public List<Product> getAllActiveProducts() {
        return productRepository.findAllActiveDetailed();
    }

    @Override
    public List<Product> search(String keyword) {
        String normalizedKeyword = normalizeText(keyword);
        if (normalizedKeyword == null) {
            return getAllActiveProducts();
        }
        return productRepository.searchActiveProducts(normalizedKeyword);
    }

    @Override
    public Product getBySku(String sku) {
        String normalizedSku = requireText(sku, "SKU");
        return productRepository.findDetailedBySku(normalizedSku)
                .orElseThrow(() -> new IllegalArgumentException("Ürün bulunamadı: " + normalizedSku));
    }

    @Override
    @Transactional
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
    @Transactional
    public Product saveProduct(String sku,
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
        String normalizedName = requireText(name, "Ürün adı");
        String normalizedCategory = normalizeText(categoryName);
        BigDecimal normalizedPrice = normalizePrice(price);

        Category category = categoryRepository.findByNameIgnoreCase(
                        normalizedCategory == null ? "Genel" : normalizedCategory)
                .orElseGet(() -> createCategory(normalizedCategory));

        Product product = productRepository.findBySku(normalizedSku).orElseGet(Product::new);
        product.setSku(normalizedSku);
        product.setName(normalizedName);
        product.setPrice(normalizedPrice);
        product.setCategory(category);
        product.setBrand(normalizeText(brand));
        product.setMaterial(normalizeText(material));
        product.setColor(normalizeText(color));
        product.setShortDescription(normalizeText(shortDescription));
        product.setLongDescription(normalizeText(longDescription));
        product.setActive(true);

        synchronizeImages(product, imageUrls);
        return productRepository.save(product);
    }

    private Category createCategory(String categoryName) {
        Category category = new Category();
        category.setName(categoryName == null ? "Genel" : categoryName);
        return categoryRepository.save(category);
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

    private void synchronizeImages(Product product, String imageUrls) {
        product.clearImages();

        String normalizedUrls = normalizeText(imageUrls);
        if (normalizedUrls == null) {
            return;
        }

        String[] urls = normalizedUrls.split("\\s*,\\s*");
        int order = 1;
        for (String url : urls) {
            String normalizedUrl = normalizeText(url);
            if (normalizedUrl != null) {
                ProductImage image = new ProductImage();
                image.setImageUrl(normalizedUrl);
                image.setDisplayOrder(order++);
                product.addImage(image);
            }
        }
    }

    private String requireText(String value, String fieldName) {
        String normalizedValue = normalizeText(value);
        if (normalizedValue == null) {
            throw new IllegalArgumentException(fieldName + " boş olamaz.");
        }
        return normalizedValue;
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String normalizedValue = value.trim();
        return normalizedValue.isEmpty() ? null : normalizedValue;
    }
}

