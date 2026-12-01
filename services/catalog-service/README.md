# TechHub Catalog Service

Catalog quản lý danh mục, thương hiệu, sản phẩm, biến thể SKU và ảnh bằng Java, Spring Boot và JDBC. Catalog sở hữu database `techhub_catalog`. Tồn kho, giỏ hàng và đơn hàng thuộc các service tương ứng. React truy cập danh mục qua REST API.

## Tổ chức mã nguồn

Request đi từ `api` qua `service`, rồi `repository` truy vấn MariaDB. `CatalogApplication.java` nằm trong package gốc `vn.techhub.catalog` để Spring Boot tìm các thành phần ở package con.

| Thư mục | Nội dung |
| --- | --- |
| `api/` | REST controller cho khách và quản trị, xử lý lỗi HTTP. |
| `service/` | Quy tắc nghiệp vụ và transaction khi lưu sản phẩm, SKU và ảnh. |
| `repository/` | Câu lệnh SQL và ánh xạ kết quả JDBC sang Java. |
| `model/` | Dữ liệu đầu vào, kết quả API và các kiểu dữ liệu dùng chung trong Catalog. |
| `config/` trong package Java | Cấu hình CORS và kiểm tra token quản trị. |
| `database/migrations/` | Các file thay đổi schema, chạy theo số thứ tự. |
| `database/seeds/` | Dữ liệu mẫu tùy chọn để thực hành trên máy local. |

## Chạy trên Windows với XAMPP

Bạn cần **JDK 21** và **XAMPP cho Windows**. Bật **MySQL** trong XAMPP Control Panel để chạy MariaDB. Bật **Apache** nếu muốn mở phpMyAdmin. [Tải JDK 21](https://adoptium.net/temurin/releases?version=21) · [Tải XAMPP](https://www.apachefriends.org/download.html) · [Mở phpMyAdmin](http://localhost/phpmyadmin/)

### Tạo database trên một máy mới

Trong PowerShell, từ thư mục gốc `techhub-ecommerce`, chạy các lệnh sau. Thay `C:\xampp` và cổng `3306` nếu máy bạn dùng cấu hình khác. Nếu tài khoản `root` có mật khẩu, thêm `-p` để nhập mật khẩu khi chạy.

```powershell
cd services/catalog-service
& C:\xampp\mysql\bin\mysql.exe --protocol=TCP -h 127.0.0.1 -P 3306 -u root --default-character-set=utf8mb4 --execute='SOURCE database/migrations/001_create_schema.sql; SOURCE database/seeds/001_demo_data.sql;'
```

Bạn cũng có thể nhập hai file qua tab **Import** của phpMyAdmin. Chạy [file tạo bảng](database/migrations/001_create_schema.sql) trước, rồi nhập [dữ liệu mẫu](database/seeds/001_demo_data.sql) nếu cần thực hành API ngay.

Chạy hai lệnh SQL sau trong phpMyAdmin hoặc trong MariaDB client với quyền quản trị. Đặt mật khẩu riêng cho `catalog_app`.

```sql
CREATE USER 'catalog_app'@'127.0.0.1' IDENTIFIED BY 'mat-khau-cua-ban';
GRANT SELECT, INSERT, UPDATE, DELETE ON techhub_catalog.* TO 'catalog_app'@'127.0.0.1';
```

Tạo file `config/catalog-local.properties` trong `services/catalog-service`. Git bỏ qua file này để giữ thông tin đăng nhập trên máy. Dùng một chuỗi ngẫu nhiên riêng cho token quản trị.

```properties
spring.datasource.password=mat-khau-cua-ban
catalog.admin-token=token-ngau-nhien-cua-ban
```

Nếu cổng MariaDB khác `3306`, thêm `spring.datasource.url=jdbc:mariadb://127.0.0.1:3307/techhub_catalog` và sửa số cổng tương ứng. Các giá trị mặc định nằm trong [application.properties](src/main/resources/application.properties).

### Chạy Java và thử API

Từ thư mục `services/catalog-service`, dùng `JAVA_HOME` để chọn thư mục JDK 21 trong PowerShell hiện tại. Thay đường dẫn ví dụ bằng nơi bạn cài JDK rồi kiểm tra `mvnw.cmd -v` hiển thị `Java version: 21...`. Maven Wrapper sẽ tải Maven trong lần đầu.

```powershell
$env:JAVA_HOME = 'C:\duong-dan\den\jdk-21'
.\mvnw.cmd -v
.\mvnw.cmd spring-boot:run
```

Mở một cửa sổ PowerShell khác để thử API.

```powershell
Invoke-RestMethod 'http://127.0.0.1:8081/api/v1/health'
Invoke-RestMethod 'http://127.0.0.1:8081/api/v1/products?category=dien-thoai&sort=price-asc'
Invoke-RestMethod 'http://127.0.0.1:8081/api/v1/products/iphone-15' | ConvertTo-Json -Depth 8
```

## Database và API

```mermaid
erDiagram
    categories ||--o{ products : gom
    brands ||--o{ products : so_huu
    products ||--o{ product_variants : co_SKU
    products ||--o{ product_images : co_anh
```

- `products` lưu tên, slug, mô tả, thông số chung và trạng thái. `product_variants` lưu cấu hình bán được, chẳng hạn `IP15-128-BLK` cho màu đen, bộ nhớ 128 GB.
- `price_vnd` là số nguyên theo đơn vị đồng và nằm ở biến thể. Giá hiển thị trong danh sách là giá thấp nhất trong số các SKU đang bật. Sản phẩm xuất hiện công khai khi có trạng thái `active` và ít nhất một SKU đang bật.
- `product_images` lưu URL, mô tả ảnh và thứ tự. Ảnh đầu tiên là ảnh bìa.

Tất cả đường dẫn bên dưới bắt đầu bằng `/api/v1`.

| Phương thức | Đường dẫn | Công dụng |
| --- | --- | --- |
| `GET` | `/health` | Kiểm tra kết nối database Catalog |
| `GET` | `/categories`, `/brands` | Danh mục và thương hiệu |
| `GET` | `/products` | Danh sách sản phẩm công khai |
| `GET` | `/products/{slug}` | Chi tiết sản phẩm, biến thể đang bật và ảnh |
| `POST` | `/admin/categories`, `/admin/brands` | Tạo danh mục hoặc thương hiệu với `name` và `slug` |
| `GET` | `/admin/products` | Danh sách quản trị, hỗ trợ lọc thêm bằng `status` |
| `GET` | `/admin/products/{id}` | Chi tiết quản trị, gồm cả biến thể đã tắt |
| `POST` | `/admin/products` | Tạo sản phẩm cùng biến thể và ảnh |
| `PUT` | `/admin/products/{id}` | Cập nhật sản phẩm cùng biến thể và ảnh |

Danh sách sản phẩm hỗ trợ `q` để tìm theo tên hoặc slug, `category` và `brand` theo slug, `page` bắt đầu từ 1, `size` tối đa 100, và `sort` với `newest`, `price-asc` hoặc `price-desc`. Kết quả có `items`, `page`, `size` và `total`.

### Tạo một sản phẩm để thực hành

Chạy từ thư mục `services/catalog-service`. Ví dụ lấy ID qua API và tạo một sản phẩm `draft`. Sản phẩm sẽ xuất hiện trong API quản trị. Dùng `PUT` cùng cấu trúc JSON và đổi `status` thành `active` để đưa lên API công khai.

```powershell
$base = 'http://127.0.0.1:8081/api/v1'
$token = ((Get-Content .\config\catalog-local.properties | Select-String '^catalog\.admin-token=').Line -split '=', 2)[1]
$category = (Invoke-RestMethod "$base/categories") | Where-Object { $_.slug -eq 'dien-thoai' }
$brand = (Invoke-RestMethod "$base/brands") | Where-Object { $_.slug -eq 'apple' }
$product = @{
    categoryId = $category.id
    brandId = $brand.id
    name = 'Điện thoại thực hành'
    slug = 'dien-thoai-thuc-hanh'
    description = 'Sản phẩm tạo qua Catalog API.'
    specifications = @{ cong_sac = 'USB-C' }
    status = 'draft'
    variants = @(@{ sku = 'THUCHANH-128'; options = @{ bo_nho = '128 GB' }; priceVnd = 7990000; active = $true })
    images = @()
}
$headers = @{ Authorization = "Bearer $token" }
$created = Invoke-RestMethod "$base/admin/products" -Method Post -Headers $headers `
    -ContentType 'application/json; charset=utf-8' -Body ($product | ConvertTo-Json -Depth 8)
$created.product
```

`PUT` nhận dữ liệu sản phẩm đầy đủ. SKU cũ giữ nguyên ID. SKU đã có mà bạn bỏ khỏi `variants` sẽ được tắt. Danh sách `images` được thay thế theo thứ tự gửi lên. Đặt `status` thành `archived` để ẩn sản phẩm. Gửi slug hoặc SKU đã dùng ở một bản ghi khác sẽ nhận `409 Conflict`.

## Thứ tự tự code lại

1. Tạo `categories`, `brands` và `products`, rồi chạy một câu `SELECT` nối ba bảng. Thêm `product_variants` và thử `MIN(price_vnd)` cho từng sản phẩm.
2. Viết `CatalogRepository` để chạy SQL bằng tham số. Dùng `CatalogController` đưa danh mục và danh sách sản phẩm lên HTTP. [CatalogRepository](src/main/java/vn/techhub/catalog/repository/CatalogRepository.java) · [CatalogController](src/main/java/vn/techhub/catalog/api/CatalogController.java)
3. Viết `CatalogService` để kiểm tra điều kiện xuất bản và lưu sản phẩm, SKU, ảnh trong cùng transaction. Thử tạo sản phẩm với một SKU đã tồn tại rồi kiểm tra bản ghi mới đã được rollback. [CatalogService](src/main/java/vn/techhub/catalog/service/CatalogService.java)
4. Từ React chạy trên `http://localhost:5173`, dùng JavaScript `fetch` để đọc danh sách và xem chi tiết theo slug. Nếu dùng origin khác, cập nhật `catalog.storefront-origin` trong cấu hình local. Các API quản trị dành cho CLI hoặc backend quản trị với Bearer token được lưu phía máy chủ.

```javascript
const response = await fetch("http://127.0.0.1:8081/api/v1/products?category=dien-thoai");
if (!response.ok) throw new Error("Không tải được danh sách sản phẩm");
const { items } = await response.json();
```
