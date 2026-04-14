package com.example.catalog.config;

import com.example.catalog.service.ProductService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

import java.math.BigDecimal;

@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner seed(ProductService productService,
                           @Value("${app.catalog.seed-demo-data:true}") boolean seedDemoData) {
        return args -> {
            if (!seedDemoData) {
                return;
            }

            if (productService.getAllActiveProducts().isEmpty()) {
                productService.saveProduct(
                        "BRD-001",
                        "6'lı Cam Su Bardağı Seti",
                        new BigDecimal("249.90"),
                        "Bardak",
                        "Evora",
                        "Cam",
                        "Şeffaf",
                        "Günlük kullanıma uygun 6'lı bardak seti",
                        "Kafe, restoran ve ev kullanımı için uygun şık bardak seti.",
                        "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=1200&q=80"
                );

                productService.saveProduct(
                        "FIN-002",
                        "4'lü Porselen Kahve Fincanı",
                        new BigDecimal("389.00"),
                        "Fincan",
                        "Lunea",
                        "Porselen",
                        "Krem",
                        "Altın detaylı modern kahve fincanı takımı",
                        "Misafir sunumlarında öne çıkan, zarif çizgili 4 kişilik kahve fincanı seti.",
                        "https://images.unsplash.com/photo-1509042239860-f550ce710b93?auto=format&fit=crop&w=1200&q=80,https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?auto=format&fit=crop&w=1200&q=80"
                );

                productService.saveProduct(
                        "SRV-003",
                        "Paslanmaz Çelik Servis Seti",
                        new BigDecimal("549.50"),
                        "Servis",
                        "Mira",
                        "Çelik",
                        "Gümüş",
                        "Günlük ve profesyonel kullanım için servis seti",
                        "Sunum tabağı, servis maşası ve kepçe ile mutfakta ve serviste çok yönlü kullanım sağlar.",
                        "https://images.unsplash.com/photo-1516035069371-29a1b244cc32?auto=format&fit=crop&w=1200&q=80"
                );
            }
        };
    }
}
