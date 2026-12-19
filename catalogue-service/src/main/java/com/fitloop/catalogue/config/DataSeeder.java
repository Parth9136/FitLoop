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
            return;
        }

        productRepository.saveAll(List.of(
                product("Festive Maroon Kurta", "Kurta", "A soft cotton kurta for festive evenings.",
                        "/garments/maroon-kurta.svg", "#7B2338", "RUNS_SMALL"),
                product("Ivory Anarkali Dress", "Dress", "Flowy anarkali for weddings and receptions.",
                        "/garments/ivory-anarkali.svg", "#E8DCC8", "TRUE_TO_SIZE"),
                product("Teal Straight Kurta", "Kurta", "Everyday straight-fit kurta with clean lines.",
                        "/garments/teal-kurta.svg", "#1F6F6B", "TRUE_TO_SIZE"),
                product("Mustard Festive Saree", "Saree", "Lightweight saree with a festive border.",
                        "/garments/mustard-saree.svg", "#D39B1B", "RUNS_LARGE")
        ));
    }

    private Product product(String name, String category, String description,
                            String imageUrl, String colourHex, String fitTendency) {
        Product product = new Product();
        product.setName(name);
        product.setCategory(category);
        product.setDescription(description);
        product.setImageUrl(imageUrl);
        product.setActive(true);

        for (String size : List.of("S", "M", "L", "XL")) {
            SizeChart chart = new SizeChart();
            chart.setFitTendency(fitTendency);
            chart.setChestReferenceCm(switch (size) {
                case "S" -> 86;
                case "M" -> 92;
                case "L" -> 98;
                default -> 104;
            });
            chart.setWaistReferenceCm(switch (size) {
                case "S" -> 72;
                case "M" -> 78;
                case "L" -> 84;
                default -> 90;
            });
            chart.setLengthReferenceCm(category.equals("Saree") ? 0 : 116);
            chart.setNote(fitTendency.equals("RUNS_SMALL")
                    ? "Customers often size up for comfort."
                    : fitTendency.equals("RUNS_LARGE")
                    ? "Relaxed fit; size down for a sharper look."
                    : "True to size.");

            ProductVariant variant = new ProductVariant();
            variant.setSize(size);
            variant.setColour(name.contains("Maroon") ? "Maroon" :
                    name.contains("Ivory") ? "Ivory" :
                            name.contains("Teal") ? "Teal" : "Mustard");
            variant.setColourHex(colourHex);
            variant.setPrice(new BigDecimal("1499.00"));
            variant.setStockQuantity(20);
            variant.setSizeChart(chart);

            product.getVariants().add(variant);
            variant.setProduct(product);
        }
        return product;
    }
}
