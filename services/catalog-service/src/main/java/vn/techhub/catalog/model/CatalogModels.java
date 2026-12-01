package vn.techhub.catalog.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.List;
import java.util.Map;

public final class CatalogModels {
    public static final String SLUG = "[a-z0-9]+(?:-[a-z0-9]+)*";

    private CatalogModels() {
    }

    public enum Taxonomy {
        CATEGORY, BRAND
    }

    public enum ProductSort {
        NEWEST, PRICE_ASC, PRICE_DESC
    }

    public record TaxonomyItem(long id, String name, String slug) {
    }

    public record ProductCard(long id, String name, String slug, String status, TaxonomyItem category,
                              TaxonomyItem brand, Long minPriceVnd, String coverImageUrl) {
    }

    public record ProductDetail(ProductCard product, String description, Map<String, String> specifications,
                                List<Variant> variants, List<Image> images) {
    }

    public record ProductPage(List<ProductCard> items, int page, int size, long total) {
    }

    public record Variant(long id, String sku, Map<String, String> options, long priceVnd, boolean active) {
    }

    public record Image(String url, String altText, int position) {
    }

    public record TaxonomyInput(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 120) @Pattern(regexp = SLUG) String slug) {
    }

    public record ProductInput(
            @NotNull @Positive Long categoryId,
            @NotNull @Positive Long brandId,
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 160) @Pattern(regexp = SLUG) String slug,
            @Size(max = 10000) String description,
            @Size(max = 40) Map<@NotBlank @Size(max = 60) String, @NotBlank @Size(max = 255) String> specifications,
            @NotBlank @Pattern(regexp = "draft|active|archived") String status,
            @NotNull @Size(max = 50) List<@NotNull @Valid VariantInput> variants,
            @NotNull @Size(max = 20) List<@NotNull @Valid ImageInput> images) {
    }

    public record VariantInput(
            @NotBlank @Pattern(regexp = "[A-Z0-9][A-Z0-9_-]{0,63}") String sku,
            @Size(max = 20) Map<@NotBlank @Size(max = 60) String, @NotBlank @Size(max = 255) String> options,
            @NotNull @Positive @Max(4294967295L) Long priceVnd,
            @NotNull Boolean active) {
    }

    public record ImageInput(
            @NotBlank @Size(max = 2048) @URL(regexp = "https?://[^\\s]+") String url,
            @Size(max = 255) String altText) {
    }
}
