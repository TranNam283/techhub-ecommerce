package vn.techhub.catalog.repository;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static vn.techhub.catalog.model.CatalogModels.*;

@Repository
public class CatalogRepository {
    private static final String PRODUCT_COLUMNS = """
            SELECT p.id, p.name, p.slug, p.status, p.description, p.specifications,
                   c.id AS category_id, c.name AS category_name, c.slug AS category_slug,
                   b.id AS brand_id, b.name AS brand_name, b.slug AS brand_slug,
                   prices.min_price_vnd, cover.url AS cover_image_url
            """;
    private static final String PRODUCT_JOINS = """
            FROM products p
            JOIN categories c ON c.id = p.category_id
            JOIN brands b ON b.id = p.brand_id
            LEFT JOIN (
                SELECT product_id, MIN(price_vnd) AS min_price_vnd
                FROM product_variants
                WHERE is_active = 1
                GROUP BY product_id
            ) prices ON prices.product_id = p.id
            LEFT JOIN product_images cover ON cover.product_id = p.id AND cover.position = 0
            """;
    private static final String PUBLISHED = "p.status = 'active' AND prices.min_price_vnd IS NOT NULL";
    private static final RowMapper<ProductCard> PRODUCT_CARD = (rs, row) -> new ProductCard(
            rs.getLong("id"), rs.getString("name"), rs.getString("slug"), rs.getString("status"),
            new TaxonomyItem(rs.getLong("category_id"), rs.getString("category_name"), rs.getString("category_slug")),
            new TaxonomyItem(rs.getLong("brand_id"), rs.getString("brand_name"), rs.getString("brand_slug")),
            rs.getObject("min_price_vnd", Long.class), rs.getString("cover_image_url"));

    private final JdbcClient jdbc;
    private final ObjectMapper json;

    public CatalogRepository(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public void checkDatabase() {
        jdbc.sql("SELECT id FROM products LIMIT 1").query(Long.class).list();
    }

    public List<TaxonomyItem> taxonomy(Taxonomy type) {
        return jdbc.sql("SELECT id, name, slug FROM " + taxonomyTable(type) + " ORDER BY name, id")
                .query(TaxonomyItem.class).list();
    }

    public TaxonomyItem insertTaxonomy(Taxonomy type, TaxonomyInput item) {
        long id = insert(jdbc.sql("INSERT INTO " + taxonomyTable(type) + " (name, slug) VALUES (?, ?)")
                .params(item.name().strip(), item.slug()));
        return new TaxonomyItem(id, item.name().strip(), item.slug());
    }

    public ProductPage products(String query, String category, String brand, String status, ProductSort sort, int page,
                                int size, boolean publishedOnly) {
        StringBuilder where = new StringBuilder(publishedOnly ? "WHERE " + PUBLISHED : "WHERE 1 = 1");
        Map<String, Object> params = new HashMap<>();

        if (query != null && !query.isBlank()) {
            where.append(" AND (p.name LIKE :query ESCAPE '!' OR p.slug LIKE :query ESCAPE '!')");
            params.put("query", "%" + query.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%");
        }
        if (category != null) {
            where.append(" AND c.slug = :category");
            params.put("category", category);
        }
        if (brand != null) {
            where.append(" AND b.slug = :brand");
            params.put("brand", brand);
        }
        if (status != null) {
            where.append(" AND p.status = :status");
            params.put("status", status);
        }

        String orderBy = switch (sort) {
            case NEWEST -> "p.created_at DESC, p.id DESC";
            case PRICE_ASC -> "prices.min_price_vnd IS NULL, prices.min_price_vnd ASC, p.id DESC";
            case PRICE_DESC -> "prices.min_price_vnd DESC, p.id DESC";
        };
        long total = jdbc.sql("SELECT COUNT(*) " + PRODUCT_JOINS + where).params(params).query(Long.class).single();
        List<ProductCard> items = jdbc.sql(PRODUCT_COLUMNS + PRODUCT_JOINS + where + " ORDER BY " + orderBy
                        + " LIMIT :size OFFSET :offset")
                .params(params).param("size", size).param("offset", (page - 1L) * size)
                .query(PRODUCT_CARD).list();
        return new ProductPage(items, page, size, total);
    }

    public Optional<ProductDetail> publishedProduct(String slug) {
        return detail(PRODUCT_COLUMNS + PRODUCT_JOINS + "WHERE p.slug = ? AND " + PUBLISHED, slug, true);
    }

    public Optional<ProductDetail> product(long id) {
        return detail(PRODUCT_COLUMNS + PRODUCT_JOINS + "WHERE p.id = ?", id, false);
    }

    private Optional<ProductDetail> detail(String sql, Object key, boolean publishedOnly) {
        Optional<ProductData> data = jdbc.sql(sql).param(key).query((rs, row) -> new ProductData(
                PRODUCT_CARD.mapRow(rs, row), rs.getString("description"), readJson(rs.getString("specifications"))))
                .optional();
        return data.map(product -> {
            long id = product.card().id();
            String variantSql = "SELECT id, sku, options, price_vnd, is_active FROM product_variants WHERE product_id = ?";
            if (publishedOnly) {
                variantSql += " AND is_active = 1";
            }
            List<Variant> variants = jdbc.sql(variantSql + " ORDER BY id").param(id).query((rs, row) -> new Variant(
                    rs.getLong("id"), rs.getString("sku"), readJson(rs.getString("options")), rs.getLong("price_vnd"),
                    rs.getBoolean("is_active"))).list();
            List<Image> images = jdbc.sql("SELECT url, alt_text, position FROM product_images WHERE product_id = ? ORDER BY position")
                    .param(id).query(Image.class).list();
            return new ProductDetail(product.card(), product.description(), product.specifications(), variants, images);
        });
    }

    public long insertProduct(ProductInput product) {
        return insert(jdbc.sql("""
                INSERT INTO products (category_id, brand_id, name, slug, description, specifications, status)
                VALUES (:category, :brand, :name, :slug, :description, :specifications, :status)
                """).params(productParams(product)));
    }

    public boolean lockProduct(long id) {
        return jdbc.sql("SELECT id FROM products WHERE id = ? FOR UPDATE").param(id).query(Long.class).optional().isPresent();
    }

    public void updateProduct(long id, ProductInput product) {
        jdbc.sql("""
                UPDATE products
                SET category_id = :category, brand_id = :brand, name = :name, slug = :slug, description = :description,
                    specifications = :specifications, status = :status
                WHERE id = :id
                """).params(productParams(product)).param("id", id).update();
    }

    public void replaceVariants(long productId, List<VariantInput> variants) {
        Set<String> existingSkus = jdbc.sql("SELECT sku FROM product_variants WHERE product_id = ?")
                .param(productId).query(String.class).set();
        jdbc.sql("UPDATE product_variants SET is_active = 0 WHERE product_id = ? AND is_active = 1").param(productId).update();
        for (VariantInput variant : variants) {
            String options = writeJson(variant.options());
            if (existingSkus.contains(variant.sku())) {
                jdbc.sql("""
                        UPDATE product_variants SET options = ?, price_vnd = ?, is_active = ?
                        WHERE product_id = ? AND sku = ?
                        """).params(options, variant.priceVnd(), variant.active(), productId, variant.sku()).update();
            } else {
                jdbc.sql("INSERT INTO product_variants (product_id, sku, options, price_vnd, is_active) VALUES (?, ?, ?, ?, ?)")
                        .params(productId, variant.sku(), options, variant.priceVnd(), variant.active()).update();
            }
        }
    }

    public void replaceImages(long productId, List<ImageInput> images) {
        jdbc.sql("DELETE FROM product_images WHERE product_id = ?").param(productId).update();
        for (int position = 0; position < images.size(); position++) {
            ImageInput image = images.get(position);
            jdbc.sql("INSERT INTO product_images (product_id, url, alt_text, position) VALUES (?, ?, ?, ?)")
                    .params(productId, image.url(), Objects.requireNonNullElse(image.altText(), ""), position).update();
        }
    }

    private Map<String, Object> productParams(ProductInput product) {
        return Map.of("category", product.categoryId(), "brand", product.brandId(), "name", product.name().strip(),
                "slug", product.slug(), "description", Objects.requireNonNullElse(product.description(), ""),
                "specifications", writeJson(product.specifications()), "status", product.status());
    }

    private static String taxonomyTable(Taxonomy type) {
        return switch (type) {
            case CATEGORY -> "categories";
            case BRAND -> "brands";
        };
    }

    private String writeJson(Map<String, String> fields) {
        return json.writeValueAsString(Objects.requireNonNullElse(fields, Map.of()));
    }

    private Map<String, String> readJson(String value) {
        return json.readValue(value, new TypeReference<>() {});
    }

    private long insert(JdbcClient.StatementSpec statement) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        statement.update(key, "id");
        return Objects.requireNonNull(key.getKey()).longValue();
    }

    private record ProductData(ProductCard card, String description, Map<String, String> specifications) {
    }
}
