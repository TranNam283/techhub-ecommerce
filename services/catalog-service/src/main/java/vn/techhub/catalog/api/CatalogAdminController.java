package vn.techhub.catalog.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

import vn.techhub.catalog.service.CatalogService;

import static vn.techhub.catalog.model.CatalogModels.*;
import static vn.techhub.catalog.model.CatalogModels.Taxonomy.*;

@RestController
@RequestMapping("/api/v1/admin")
public class CatalogAdminController {
    private final CatalogService service;

    public CatalogAdminController(CatalogService service) {
        this.service = service;
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public TaxonomyItem createCategory(@Valid @RequestBody TaxonomyInput category) {
        return service.createTaxonomy(CATEGORY, category);
    }

    @PostMapping("/brands")
    @ResponseStatus(HttpStatus.CREATED)
    public TaxonomyItem createBrand(@Valid @RequestBody TaxonomyInput brand) {
        return service.createTaxonomy(BRAND, brand);
    }

    @GetMapping("/products")
    public ProductPage products(
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) @Size(max = 120) @Pattern(regexp = SLUG) String category,
            @RequestParam(required = false) @Size(max = 120) @Pattern(regexp = SLUG) String brand,
            @RequestParam(required = false) @Pattern(regexp = "draft|active|archived") String status,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.products(q, category, brand, status, sort, page, size, false);
    }

    @GetMapping("/products/{id}")
    public ProductDetail product(@PathVariable @Positive long id) {
        return service.product(id);
    }

    @PostMapping("/products")
    public ResponseEntity<ProductDetail> createProduct(@Valid @RequestBody ProductInput product) {
        ProductDetail created = service.createProduct(product);
        URI location = URI.create("/api/v1/admin/products/" + created.product().id());
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/products/{id}")
    public ProductDetail updateProduct(@PathVariable @Positive long id, @Valid @RequestBody ProductInput product) {
        return service.updateProduct(id, product);
    }
}
