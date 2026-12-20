package com.fitloop.catalogue.config;

import com.fitloop.catalogue.model.Product;
import com.fitloop.catalogue.model.ProductVariant;
import com.fitloop.catalogue.model.SizeChart;
import com.fitloop.catalogue.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final ProductRepository productRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (productRepository.count() > 0) {
            boolean hasOldSeed = productRepository.findAll().stream()
                    .anyMatch(p -> p.getImageUrl() != null && (p.getImageUrl().startsWith("/garments/") || p.getImageUrl().contains("unsplash")));
            // Reseed when old/demo data is detected so the catalogue looks like a real store.
            if (!hasOldSeed) return;
            productRepository.deleteAll();
        }

        productRepository.saveAll(List.of(
                product("Roadster Men Maroon Solid Cotton Kurta", "Kurtas",
                        "Classic maroon cotton kurta with a mandarin collar. Comfortable for festive and casual wear.",
                        "https://images.unsplash.com/photo-1597983073493-88cd35cf93b0?w=900&h=1200&fit=crop&auto=format&q=80",
                        "#7B2338", "RUNS_SMALL", "1299.00"),
                product("Anouk Ivory Floral Anarkali Kurta", "Kurtas",
                        "Ivory anarkali with elegant flare and breathable fabric for celebrations.",
                        "https://images.unsplash.com/photo-1610030469983-98e550d6193c?w=900&h=1200&fit=crop&auto=format&q=80",
                        "#E8DCC8", "TRUE_TO_SIZE", "1899.00"),
                product("H&M Teal Relaxed Fit Shirt", "Shirts",
                        "Relaxed-fit teal shirt with a clean everyday silhouette.",
                        "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?w=900&h=1200&fit=crop&auto=format&q=80",
                        "#1F6F6B", "TRUE_TO_SIZE", "1499.00"),
                product("SASSAFRAS Mustard Wrap Dress", "Dresses",
                        "Mustard wrap dress with a flattering fit for brunches and outings.",
                        "https://images.unsplash.com/photo-1539008835657-9e8e9680c956?w=900&h=1200&fit=crop&auto=format&q=80",
                        "#D39B1B", "RUNS_LARGE", "1699.00"),
                product("Levis Men Blue Denim Jacket", "Jackets",
                        "Classic blue denim jacket with a structured fit.",
                        "https://images.unsplash.com/photo-1495105787522-5334e3ffa0ef?w=900&h=1200&fit=crop&auto=format&q=80",
                        "#2E5C9A", "TRUE_TO_SIZE", "2999.00"),
                product("Mast & Harbour Women Black Solid Top", "Tops",
                        "Black everyday top with a soft drape and easy fit.",
                        "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=900&h=1200&fit=crop&auto=format&q=80",
                        "#1F1F1F", "TRUE_TO_SIZE", "999.00")
        ));
    }

    private Product product(String name, String category, String description,
                            String imageUrl, String colourHex, String fitTendency, String price) {
        Product product = new Product();
        product.setName(name);
        product.setCategory(category);
        product.setDescription(description);
        product.setImageUrl(imageUrl);
        product.setActive(true);

        for (String size : List.of("S", "M", "L", "XL")) {
            SizeChart chart = new SizeChart();
            chart.setFitTendency(fitTendency);
            chart.setChestReferenceCm(switch (size) { case "S" -> 86; case "M" -> 92; case "L" -> 98; default -> 104; });
            chart.setWaistReferenceCm(switch (size) { case "S" -> 72; case "M" -> 78; case "L" -> 84; default -> 90; });
            chart.setLengthReferenceCm(116);
            chart.setNote(fitTendency.equals("RUNS_SMALL")
                    ? "Customers often size up for comfort."
                    : fitTendency.equals("RUNS_LARGE")
                    ? "Relaxed fit; size down for a sharper look."
                    : "True to size.");

            ProductVariant variant = new ProductVariant();
            variant.setSize(size);
            variant.setColour(name.contains("Maroon") ? "Maroon" : name.contains("Ivory") ? "Ivory" : name.contains("Teal") ? "Teal" : name.contains("Mustard") ? "Mustard" : name.contains("Blue") ? "Blue" : "Black");
            variant.setColourHex(colourHex);
            variant.setPrice(new BigDecimal(price));
            variant.setStockQuantity(20);
            variant.setSizeChart(chart);
            product.getVariants().add(variant);
            variant.setProduct(product);
        }
        return product;
    }
}
