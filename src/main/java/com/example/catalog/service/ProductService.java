package com.example.catalog.service;

import com.example.catalog.dto.ProductCsvRow;
import com.example.catalog.entity.Product;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {

    List<Product> getAllActiveProducts();

    List<Product> search(String keyword);

    Product getBySku(String sku);

    Product saveProduct(ProductCsvRow row);

    Product saveProduct(String sku,
                        String name,
                        BigDecimal price,
                        String categoryName,
                        String brand,
                        String material,
                        String color,
                        String shortDescription,
                        String longDescription,
                        String imageUrls);
}

