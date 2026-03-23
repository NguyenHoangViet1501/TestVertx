# MiniEcommerce API — Vert.x 3.9.16

API quản lý sản phẩm và giỏ hàng, được migrate từ Spring Boot 3.4.3 sang Vert.x 3.9.16.

## Yêu cầu

- Java 17+
- MySQL 8.x (localhost:3306, user: `root`, password: `root`)
- Maven 3.8+

## Cách chạy

```bash
# Build
mvn clean compile

# Chạy
mvn compile exec:java -Dexec.mainClass="com.backend.ecommerce.MainVerticle"

# Hoặc chạy trực tiếp MainVerticle.main() từ IDE
```

Server sẽ start tại `http://localhost:8080`

## Swagger UI

```
http://localhost:8080/swagger-ui
```

## API Endpoints

| Method | Path | Mô tả |
|--------|------|--------|
| GET | `/api/products` | Lấy danh sách tất cả sản phẩm |
| GET | `/api/products/{id}` | Lấy chi tiết sản phẩm theo ID |
| POST | `/api/cart` | Thêm sản phẩm vào giỏ hàng |
| GET | `/api/cart` | Xem giỏ hàng |
| PUT | `/api/cart/{productId}` | Cập nhật số lượng sản phẩm |
| DELETE | `/api/cart/{productId}` | Xóa sản phẩm khỏi giỏ hàng |

## Cấu trúc project

```
src/main/java/com/backend/ecommerce/
├── MainVerticle.java              ← Entry point, route config, DB init
├── config/
│   └── DatabaseConfig.java        ← Khởi tạo JDBCClient
├── handler/
│   ├── ProductHandler.java        ← Xử lý API Product
│   └── CartHandler.java           ← Xử lý API Cart
├── repository/
│   ├── ProductRepository.java     ← Async JDBC cho bảng products
│   └── CartItemRepository.java    ← Async JDBC cho bảng cart_items
├── entity/
│   ├── Product.java               ← POJO
│   └── CartItem.java              ← POJO
├── dto/
│   ├── request/
│   │   └── CartRequest.java
│   └── response/
│       ├── ApiResponse.java
│       ├── ProductResponse.java
│       ├── CartResponse.java
│       └── CartItemResponse.java
└── exception/
    ├── AppException.java
    └── ErrorCode.java
```

---

## So sánh Spring Boot vs Vert.x 3.9.16

### 1. Mô hình xử lý

| | Spring Boot | Vert.x |
|--|-------------|--------|
| Mô hình | **Blocking** — Thread-per-request | **Non-blocking** — Event Loop (async) |
| Thread | Tomcat tạo 1 thread/request | 1 Event Loop thread xử lý nhiều request |
| I/O | Thread chờ DB → bị block | Gửi query → callback khi có kết quả |

```java
// Spring Boot — BLOCKING
public List<ProductResponse> getAllProducts() {
    return productRepository.findAll()  // Thread bị block
            .stream().map(this::toProductResponse).toList();
}

// Vert.x — NON-BLOCKING
public void findAll(Handler<AsyncResult<List<Product>>> handler) {
    dbClient.query("SELECT * FROM products", res -> {
        // Callback, thread KHÔNG bị block
        handler.handle(Future.succeededFuture(products));
    });
}
```

### 2. Entry Point

| | Spring Boot | Vert.x |
|--|-------------|--------|
| File | `Application.java` | `MainVerticle.java` |
| Khởi động | `SpringApplication.run(...)` — tự cấu hình tất cả | `Vertx.vertx().deployVerticle(...)` — tự setup từng thành phần |
| HTTP Server | Embedded Tomcat (tự động) | Tự tạo `vertx.createHttpServer()` |

### 3. Dependency Injection

| | Spring Boot | Vert.x |
|--|-------------|--------|
| Cơ chế | Spring IoC tự động (`@Service`, `@Autowired`) | **Không có** — wiring thủ công trong MainVerticle |

```java
// Spring Boot
@Service
@RequiredArgsConstructor
public class ProductServiceImpl {
    ProductRepository productRepository;  // Spring tự inject
}

// Vert.x — tự tạo và truyền
ProductRepository productRepo = new ProductRepository(dbClient);
ProductHandler productHandler = new ProductHandler(productRepo);
```

### 4. REST Controller vs Handler

| | Spring Boot | Vert.x |
|--|-------------|--------|
| Khai báo route | `@RestController` + `@GetMapping` | `router.get("/path").handler(...)` |
| Path param | `@PathVariable Long id` | `ctx.pathParam("id")` |
| Request body | `@RequestBody CartRequest` | `ctx.getBodyAsJson()` |
| Response | `return ApiResponse<T>` (auto-serialize) | `ctx.response().end(json.encode())` |

```java
// Spring Boot
@GetMapping("/{id}")
public ApiResponse<ProductResponse> getProductById(@PathVariable Long id) {
    return ApiResponse.builder().result(product).build(); // Jackson tự serialize
}

// Vert.x
public void getProductById(RoutingContext ctx) {
    Long id = Long.parseLong(ctx.pathParam("id"));
    productRepository.findById(id, res -> {
        ctx.response().end(response.encode()); // Build JSON thủ công
    });
}
```

### 5. Database Access

| | Spring Boot (JPA) | Vert.x (JDBC Client) |
|--|-------------|--------|
| ORM | Hibernate — tự map Entity ↔ Table | **Không có** — SQL thủ công |
| Repository | `extends JpaRepository` → sẵn `findAll()`, `save()`... | Tự viết SQL + async callbacks |
| Relationship | `@ManyToOne Product product` | `Long productId` + tự JOIN |

```java
// Spring Boot — 0 dòng SQL
public interface ProductRepository extends JpaRepository<Product, Long> {}

// Vert.x — viết SQL thủ công
public void findById(Long id, Handler<AsyncResult<Product>> handler) {
    dbClient.queryWithParams("SELECT * FROM products WHERE id = ?",
        new JsonArray().add(id), res -> { ... });
}
```

### 6. Validation

| | Spring Boot | Vert.x |
|--|-------------|--------|
| Cơ chế | `@Valid` + `@NotNull`, `@Positive` | Validation thủ công trong handler |

```java
// Spring Boot — tự động
public ApiResponse addToCart(@RequestBody @Valid CartRequest request) { }

// Vert.x — thủ công
if (body == null || body.getLong("productId") == null) {
    sendError(ctx, ErrorCode.INVALID_REQUEST, "productId is required");
    return;
}
```

### 7. Exception Handling

| | Spring Boot | Vert.x |
|--|-------------|--------|
| Cơ chế | `@RestControllerAdvice` + `@ExceptionHandler` | `router.route().failureHandler(...)` + xử lý trong handler |
| HTTP Status | `HttpStatus` enum | `int` (200, 404, 500) |

### 8. JSON Serialization

| | Spring Boot | Vert.x 3.9.16 |
|--|-------------|----------------|
| Thư viện | Jackson (auto) | `JsonObject` / `JsonArray` thủ công |
| BigDecimal | ✅ Hỗ trợ | ❌ Phải `.doubleValue()` |

### 9. Cấu hình

| | Spring Boot | Vert.x |
|--|-------------|--------|
| File | `application.properties` | `config.json` |
| Đọc | Tự động `@Value`, `@ConfigurationProperties` | Tự đọc file, parse `JsonObject` |

### 10. Tổng kết

| | Spring Boot | Vert.x |
|--|-------------|--------|
| ✅ Ưu điểm | Ít boilerplate, ecosystem lớn, dễ học | Hiệu năng cao, nhẹ, kiểm soát hoàn toàn |
| ❌ Nhược điểm | Nặng (memory), blocking I/O | Nhiều boilerplate, callback hell, không có sẵn DI/ORM |
| 🎯 Phù hợp | CRUD apps, enterprise, team lớn | High-concurrency, real-time, microservices |
