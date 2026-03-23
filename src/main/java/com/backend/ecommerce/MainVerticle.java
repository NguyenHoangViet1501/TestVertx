package com.backend.ecommerce;

import com.backend.ecommerce.config.DatabaseConfig;
import com.backend.ecommerce.handler.CartHandler;
import com.backend.ecommerce.handler.ProductHandler;
import com.backend.ecommerce.repository.CartItemRepository;
import com.backend.ecommerce.repository.ProductRepository;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.jdbc.JDBCClient;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.BodyHandler;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class MainVerticle extends AbstractVerticle {

    @Override
    public void start() {
        // 1. Doc config
        JsonObject config = loadConfig();

        // 2. Tao JDBC Client
        JDBCClient dbClient = DatabaseConfig.create(vertx, config);

        // 3. Chay schema.sql & data.sql
        initDatabase(dbClient);

        // 4. Tao repositories
        ProductRepository productRepo = new ProductRepository(dbClient);
        CartItemRepository cartItemRepo = new CartItemRepository(dbClient);

        // 5. Tao handlers
        ProductHandler productHandler = new ProductHandler(productRepo);
        CartHandler cartHandler = new CartHandler(cartItemRepo, productRepo);

        // 6. Cau hinh Router
        Router router = Router.router(vertx);
        router.route().handler(BodyHandler.create());

        // Product routes
        router.get("/api/products").handler(productHandler::getAllProducts);
        router.get("/api/products/:id").handler(productHandler::getProductById);

        // Cart routes
        router.post("/api/cart").handler(cartHandler::addToCart);
        router.get("/api/cart").handler(cartHandler::getCart);
        router.delete("/api/cart/:productId").handler(cartHandler::removeFromCart);
        router.put("/api/cart/:productId").handler(cartHandler::updateCartItemQuantity);

        // Swagger UI routes
        router.get("/swagger.json").handler(ctx -> {
            try (InputStream is = getClass().getResourceAsStream("/swagger.json")) {
                if (is != null) {
                    String spec = new Scanner(is, StandardCharsets.UTF_8).useDelimiter("\\A").next();
                    ctx.response()
                            .putHeader("Content-Type", "application/json")
                            .end(spec);
                } else {
                    ctx.response().setStatusCode(404).end("swagger.json not found");
                }
            } catch (Exception e) {
                ctx.response().setStatusCode(500).end(e.getMessage());
            }
        });

        router.get("/swagger-ui").handler(ctx -> {
            try (InputStream is = getClass().getResourceAsStream("/swagger-ui.html")) {
                if (is != null) {
                    String html = new Scanner(is, StandardCharsets.UTF_8).useDelimiter("\\A").next();
                    ctx.response()
                            .putHeader("Content-Type", "text/html")
                            .end(html);
                } else {
                    ctx.response().setStatusCode(404).end("swagger-ui.html not found");
                }
            } catch (Exception e) {
                ctx.response().setStatusCode(500).end(e.getMessage());
            }
        });

        // Global failure handler (thay @RestControllerAdvice)
        router.route().failureHandler(ctx -> {
            Throwable failure = ctx.failure();
            int statusCode = ctx.statusCode() > 0 ? ctx.statusCode() : 500;

            JsonObject response = new JsonObject()
                    .put("code", 9999)
                    .put("success", false)
                    .put("message", failure != null ? failure.getMessage() : "Unknown error");

            ctx.response()
                    .putHeader("Content-Type", "application/json")
                    .setStatusCode(statusCode)
                    .end(response.encode());
        });

        // 7. Start HTTP Server
        int port = config.getInteger("http.port", 8080);
        vertx.createHttpServer()
                .requestHandler(router)
                .listen(port, res -> {
                    if (res.succeeded()) {
                        System.out.println("Server started on port " + port);
                        System.out.println("Swagger UI: http://localhost:" + port + "/swagger-ui");
                    } else {
                        System.err.println("Failed to start server: " + res.cause().getMessage());
                    }
                });
    }

    private JsonObject loadConfig() {
        try (InputStream is = getClass().getResourceAsStream("/config.json")) {
            if (is == null)
                return new JsonObject();
            String json = new Scanner(is, StandardCharsets.UTF_8).useDelimiter("\\A").next();
            return new JsonObject(json);
        } catch (Exception e) {
            System.err.println("Failed to load config: " + e.getMessage());
            return new JsonObject();
        }
    }

    private void initDatabase(JDBCClient dbClient) {
        executeSqlFile(dbClient, "/schema.sql");
        executeSqlFile(dbClient, "/data.sql");
    }

    private void executeSqlFile(JDBCClient dbClient, String resourcePath) {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null)
                return;
            String sql = new Scanner(is, StandardCharsets.UTF_8).useDelimiter("\\A").next();
            for (String statement : sql.split(";")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                    dbClient.update(trimmed, res -> {
                        if (res.failed()) {
                            System.err.println("SQL error: " + res.cause().getMessage());
                        }
                    });
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to execute " + resourcePath + ": " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        Vertx vertx = Vertx.vertx();
        vertx.deployVerticle(new MainVerticle());
    }
}
