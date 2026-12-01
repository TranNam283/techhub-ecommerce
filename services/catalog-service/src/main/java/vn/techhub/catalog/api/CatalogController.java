package vn.techhub.catalog.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import vn.techhub.catalog.service.CatalogService;

import static vn.techhub.catalog.model.CatalogModels.*;
import static vn.techhub.catalog.model.CatalogModels.Taxonomy.*;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        service.checkDatabase();
        return Map.of("status", "UP");
    }

    @GetMapping("/categories")
    public List<TaxonomyItem> categories() {
        return service.taxonomy(CATEGORY);
    }

    @GetMapping("/brands")
    public List<TaxonomyItem> brands() {
        return service.taxonomy(BRAND);
    }

    @GetMapping("/products")
    public ProductPage products(
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) @Size(max = 120) @Pattern(regexp = SLUG) String category,
            @RequestParam(required = false) @Size(max = 120) @Pattern(regexp = SLUG) String brand,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.products(q, category, brand, null, sort, page, size, true);
    }

    @GetMapping("/products/{slug}")
    public ProductDetail product(@PathVariable @Size(max = 160) @Pattern(regexp = SLUG) String slug) {
        return service.publishedProduct(slug);
    }
}
