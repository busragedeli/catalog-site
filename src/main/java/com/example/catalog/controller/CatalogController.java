package com.example.catalog.controller;

import com.example.catalog.entity.Product;
import com.example.catalog.service.ProductService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Controller
public class CatalogController {

    private final ProductService productService;
    private final String whatsappNumber;
    private final String baseUrl;

    public CatalogController(ProductService productService,
                             @Value("${app.catalog.whatsapp-number:905000000000}") String whatsappNumber,
                             @Value("${app.catalog.base-url:http://localhost:8080}") String baseUrl) {
        this.productService = productService;
        this.whatsappNumber = whatsappNumber;
        this.baseUrl = normalizeBaseUrl(baseUrl);
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) String q, Model model) {
        List<Product> products = productService.search(q);
        model.addAttribute("products", products);
        model.addAttribute("query", q == null ? "" : q.trim());
        model.addAttribute("pageTitle", "Züccaciye Kataloğu | Bardak, Fincan ve Servis Ürünleri");
        model.addAttribute("pageDescription", "Züccaciye ürünlerini listeleyebileceğiniz, arayabileceğiniz ve CSV ile yönetebileceğiniz modern katalog sitesi.");
        model.addAttribute("canonicalUrl", baseUrl + "/");
        model.addAttribute("ogImage", products.isEmpty() || products.get(0).getImages().isEmpty()
                ? null
                : products.get(0).getImages().get(0).getImageUrl());
        return "catalog/index";
    }

    @GetMapping("/product/{sku}")
    public String detail(@PathVariable String sku, Model model) {
        Product product = productService.getBySku(sku);
        String message = "Merhaba, " + product.getName() + " ürünü hakkında bilgi almak istiyorum.";
        String whatsappUrl = "https://wa.me/" + whatsappNumber
                + "?text=" + UriUtils.encode(message, StandardCharsets.UTF_8);

        model.addAttribute("pageTitle", product.getName() + " | Züccaciye Kataloğu");
        model.addAttribute("pageDescription", resolveDescription(product));
        model.addAttribute("canonicalUrl", baseUrl + "/product/" + product.getSku());
        model.addAttribute("ogImage", product.getImages().isEmpty() ? null : product.getImages().get(0).getImageUrl());
        model.addAttribute("product", product);
        model.addAttribute("whatsappUrl", whatsappUrl);
        return "catalog/detail";
    }

    private String resolveDescription(Product product) {
        if (product.getShortDescription() != null && !product.getShortDescription().isBlank()) {
            return product.getShortDescription();
        }
        if (product.getLongDescription() != null && !product.getLongDescription().isBlank()) {
            return product.getLongDescription();
        }
        return product.getName() + " ürün detay sayfası.";
    }

    private String normalizeBaseUrl(String value) {
        String normalized = value == null ? "http://localhost:8080" : value.trim();
        if (normalized.endsWith("/")) {
            return normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
