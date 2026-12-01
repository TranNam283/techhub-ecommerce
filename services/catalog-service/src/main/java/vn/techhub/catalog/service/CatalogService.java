package vn.techhub.catalog.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import vn.techhub.catalog.repository.CatalogRepository;

import static vn.techhub.catalog.model.CatalogModels.*;

@Service
public class CatalogService {
    private final CatalogRepository repository;

    public CatalogService(CatalogRepository repository) {
        this.repository = repository;
    }

    public void checkDatabase() {
        repository.checkDatabase();
    }

    public List<TaxonomyItem> taxonomy(Taxonomy type) {
        return repository.taxonomy(type);
    }

    public TaxonomyItem createTaxonomy(Taxonomy type, TaxonomyInput item) {
        return repository.insertTaxonomy(type, item);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ProductPage products(String query, String category, String brand, String status, String sort,
                                int page, int size, boolean publishedOnly) {
        ProductSort productSort = switch (sort) {
            case "newest" -> ProductSort.NEWEST;
            case "price-asc" -> ProductSort.PRICE_ASC;
            case "price-desc" -> ProductSort.PRICE_DESC;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sort phải là newest, price-asc hoặc price-desc.");
        };
        return repository.products(query, category, brand, status, productSort, page, size, publishedOnly);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ProductDetail publishedProduct(String slug) {
        return repository.publishedProduct(slug).orElseThrow(CatalogService::productNotFound);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ProductDetail product(long id) {
        return repository.product(id).orElseThrow(CatalogService::productNotFound);
    }

    @Transactional
    public ProductDetail createProduct(ProductInput product) {
        validateVariants(product);
        long id = repository.insertProduct(product);
        return saveVariantsAndImages(id, product);
    }

    @Transactional
    public ProductDetail updateProduct(long id, ProductInput product) {
        validateVariants(product);
        if (!repository.lockProduct(id)) {
            throw productNotFound();
        }
        repository.updateProduct(id, product);
        return saveVariantsAndImages(id, product);
    }

    private ProductDetail saveVariantsAndImages(long id, ProductInput product) {
        repository.replaceVariants(id, product.variants());
        repository.replaceImages(id, product.images());
        return repository.product(id).orElseThrow(CatalogService::productNotFound);
    }

    private void validateVariants(ProductInput product) {
        List<VariantInput> variants = product.variants();
        if (variants.stream().map(VariantInput::sku).distinct().count() != variants.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mỗi SKU chỉ được xuất hiện một lần trong variants.");
        }
        if ("active".equals(product.status()) && variants.stream().noneMatch(VariantInput::active)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sản phẩm active cần ít nhất một biến thể active.");
        }
    }

    private static ResponseStatusException productNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm.");
    }
}
