package com.example.catalog.controller;

import com.example.catalog.entity.Product;
import com.example.catalog.service.ProductService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
public class SeoController {

    private final ProductService productService;
    private final String baseUrl;

    public SeoController(ProductService productService,
                         @Value("${app.catalog.base-url:http://localhost:8080}") String baseUrl) {
        this.productService = productService;
        this.baseUrl = normalizeBaseUrl(baseUrl);
    }

    @ResponseBody
    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robots() {
        return "User-agent: *\n"
                + "Allow: /\n"
                + "Disallow: /admin/\n\n"
                + "Sitemap: " + baseUrl + "/sitemap.xml\n";
    }

    @ResponseBody
    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemap() {
        List<Product> products = productService.getAllActiveProducts();

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");
        appendUrl(xml, baseUrl + "/", "daily", "1.0");

        for (Product product : products) {
            appendUrl(xml, baseUrl + "/product/" + product.getSku(), "weekly", "0.8");
        }

        xml.append("</urlset>");
        return xml.toString();
    }

    private void appendUrl(StringBuilder xml, String loc, String changeFreq, String priority) {
        xml.append("<url>");
        xml.append("<loc>").append(escapeXml(loc)).append("</loc>");
        xml.append("<changefreq>").append(changeFreq).append("</changefreq>");
        xml.append("<priority>").append(priority).append("</priority>");
        xml.append("</url>");
    }

    private String normalizeBaseUrl(String value) {
        String normalized = value == null ? "http://localhost:8080" : value.trim();
        if (normalized.endsWith("/")) {
            return normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private String escapeXml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
