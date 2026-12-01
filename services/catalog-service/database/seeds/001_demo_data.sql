-- Optional sample data for local development.
USE techhub_catalog;
SET NAMES utf8mb4;

START TRANSACTION;

INSERT INTO categories (name, slug) VALUES
    ('Điện thoại', 'dien-thoai'), ('Laptop', 'laptop'), ('Phụ kiện', 'phu-kien')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO brands (name, slug) VALUES
    ('Apple', 'apple'), ('Samsung', 'samsung'), ('Acer', 'acer')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO products (category_id, brand_id, name, slug, description, specifications, status)
SELECT c.id, b.id, 'iPhone 15', 'iphone-15', 'Mẫu điện thoại dùng để thực hành Catalog API.',
       JSON_OBJECT('man_hinh', 'OLED', 'cong_sac', 'USB-C'), 'active'
FROM categories c JOIN brands b ON b.slug = 'apple'
WHERE c.slug = 'dien-thoai'
ON DUPLICATE KEY UPDATE products.id = products.id;

INSERT INTO products (category_id, brand_id, name, slug, description, specifications, status)
SELECT c.id, b.id, 'Samsung Galaxy A55', 'samsung-galaxy-a55', 'Mẫu điện thoại Samsung trong dữ liệu demo.',
       JSON_OBJECT('man_hinh', 'Super AMOLED'), 'active'
FROM categories c JOIN brands b ON b.slug = 'samsung'
WHERE c.slug = 'dien-thoai'
ON DUPLICATE KEY UPDATE products.id = products.id;

INSERT INTO products (category_id, brand_id, name, slug, description, specifications, status)
SELECT c.id, b.id, 'Acer Aspire 5', 'acer-aspire-5', 'Mẫu laptop Acer trong dữ liệu demo.',
       JSON_OBJECT('he_dieu_hanh', 'Windows'), 'active'
FROM categories c JOIN brands b ON b.slug = 'acer'
WHERE c.slug = 'laptop'
ON DUPLICATE KEY UPDATE products.id = products.id;

INSERT INTO product_variants (product_id, sku, options, price_vnd)
SELECT id, 'IP15-128-BLK', JSON_OBJECT('mau', 'Đen', 'bo_nho', '128 GB'), 16990000
FROM products WHERE slug = 'iphone-15'
ON DUPLICATE KEY UPDATE product_variants.id = product_variants.id;

INSERT INTO product_variants (product_id, sku, options, price_vnd)
SELECT id, 'IP15-256-BLU', JSON_OBJECT('mau', 'Xanh', 'bo_nho', '256 GB'), 19990000
FROM products WHERE slug = 'iphone-15'
ON DUPLICATE KEY UPDATE product_variants.id = product_variants.id;

INSERT INTO product_variants (product_id, sku, options, price_vnd)
SELECT id, 'A55-128-NAVY', JSON_OBJECT('mau', 'Xanh navy', 'bo_nho', '128 GB'), 8490000
FROM products WHERE slug = 'samsung-galaxy-a55'
ON DUPLICATE KEY UPDATE product_variants.id = product_variants.id;

INSERT INTO product_variants (product_id, sku, options, price_vnd)
SELECT id, 'ASPIRE5-16-512', JSON_OBJECT('ram', '16 GB', 'ssd', '512 GB'), 13990000
FROM products WHERE slug = 'acer-aspire-5'
ON DUPLICATE KEY UPDATE product_variants.id = product_variants.id;

COMMIT;
