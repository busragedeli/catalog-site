package com.example.catalog.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ImageStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp", ".gif");
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final Path uploadBaseDirectory;

    public ImageStorageService(@Value("${app.catalog.upload-base-dir:data/uploads}") String uploadBaseDirectory) {
        this.uploadBaseDirectory = Paths.get(uploadBaseDirectory).toAbsolutePath().normalize();
    }

    public List<String> storeProductImages(String sku, MultipartFile[] images) throws IOException {
        if (images == null || images.length == 0) {
            throw new IllegalArgumentException("Yüklenecek en az bir görsel seçmelisiniz.");
        }

        String normalizedSku = normalizeFolderName(sku);
        Path targetDirectory = uploadBaseDirectory.resolve("products").resolve(normalizedSku);
        Files.createDirectories(targetDirectory);

        List<String> storedPaths = new ArrayList<>();
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        int index = 1;

        for (MultipartFile image : images) {
            if (image == null || image.isEmpty()) {
                continue;
            }

            String extension = resolveExtension(image.getOriginalFilename());
            String fileName = normalizedSku + "-" + timestamp + "-" + index++ + extension;
            Path targetFile = targetDirectory.resolve(fileName).normalize();

            if (!targetFile.startsWith(targetDirectory)) {
                throw new IllegalArgumentException("Geçersiz dosya yolu algılandı.");
            }

            try (InputStream inputStream = image.getInputStream()) {
                Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }

            storedPaths.add("/uploads/products/" + normalizedSku + "/" + fileName);
        }

        if (storedPaths.isEmpty()) {
            throw new IllegalArgumentException("Yüklenecek en az bir görsel seçmelisiniz.");
        }

        return storedPaths;
    }

    private String resolveExtension(String originalFilename) {
        String cleanName = StringUtils.hasText(originalFilename) ? originalFilename.trim() : "";
        int lastDotIndex = cleanName.lastIndexOf('.');
        if (lastDotIndex < 0) {
            throw new IllegalArgumentException("Dosya uzantısı eksik. JPG, PNG veya WEBP kullanın.");
        }

        String extension = cleanName.substring(lastDotIndex).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Desteklenmeyen dosya türü: " + extension);
        }
        return extension;
    }

    private String normalizeFolderName(String value) {
        String source = StringUtils.hasText(value) ? value.trim() : "genel";
        String normalized = Normalizer.normalize(source, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("[^a-zA-Z0-9-_]+", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-|-$", "")
                .toLowerCase(Locale.ROOT);
        return normalized.isBlank() ? "genel" : normalized;
    }
}

