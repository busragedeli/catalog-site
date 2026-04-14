package com.example.catalog.controller;

import com.example.catalog.service.CsvImportService;
import com.example.catalog.service.ExcelCatalogService;
import com.example.catalog.service.ImageStorageService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class AdminProductController {

    private final CsvImportService csvImportService;
    private final ExcelCatalogService excelCatalogService;
    private final ImageStorageService imageStorageService;

    public AdminProductController(CsvImportService csvImportService,
                                  ExcelCatalogService excelCatalogService,
                                  ImageStorageService imageStorageService) {
        this.csvImportService = csvImportService;
        this.excelCatalogService = excelCatalogService;
        this.imageStorageService = imageStorageService;
    }

    @GetMapping("/admin/upload")
    public String uploadPage() {
        return "admin/upload";
    }

    @PostMapping("/admin/upload")
    public String uploadSpreadsheet(@RequestParam("file") MultipartFile file,
                                    RedirectAttributes redirectAttributes) {
        try {
            int count = importByFileType(file);
            redirectAttributes.addFlashAttribute("message", count + " ürün yüklendi veya güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Dosya yükleme hatası: " + e.getMessage());
        }
        return "redirect:/admin/upload";
    }

    @GetMapping("/admin/template.xlsx")
    public ResponseEntity<byte[]> downloadExcelTemplate() throws Exception {
        return buildExcelDownloadResponse(
                excelCatalogService.createTemplateWorkbook(),
                "catalog-products-template.xlsx"
        );
    }

    @GetMapping("/admin/export.xlsx")
    public ResponseEntity<byte[]> exportExcel() throws Exception {
        return buildExcelDownloadResponse(
                excelCatalogService.exportProductsWorkbook(),
                "catalog-products-export.xlsx"
        );
    }

    @PostMapping("/admin/upload-images")
    public String uploadImages(@RequestParam(value = "sku", required = false) String sku,
                               @RequestParam("images") MultipartFile[] images,
                               RedirectAttributes redirectAttributes) {
        try {
            List<String> imagePaths = imageStorageService.storeProductImages(sku, images);
            redirectAttributes.addFlashAttribute("imageMessage", imagePaths.size() + " görsel yüklendi.");
            redirectAttributes.addFlashAttribute("uploadedImagePaths", imagePaths);
            redirectAttributes.addFlashAttribute("uploadedImagePathsValue", String.join(",", imagePaths));
            redirectAttributes.addFlashAttribute("uploadedImageSku", sku == null ? "" : sku.trim());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("uploadedImageSku", sku == null ? "" : sku.trim());
            redirectAttributes.addFlashAttribute("imageError", "Görsel yükleme hatası: " + e.getMessage());
        }
        return "redirect:/admin/upload";
    }

    private int importByFileType(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Yüklenecek bir dosya seçmelisiniz.");
        }

        String filename = file.getOriginalFilename();
        String lowerName = filename == null ? "" : filename.toLowerCase();
        if (lowerName.endsWith(".xlsx")) {
            return excelCatalogService.importProducts(file);
        }
        if (lowerName.endsWith(".csv")) {
            return csvImportService.importProducts(file);
        }
        throw new IllegalArgumentException("Sadece .xlsx veya .csv dosyası yükleyebilirsin.");
    }

    private ResponseEntity<byte[]> buildExcelDownloadResponse(byte[] content, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }
}
