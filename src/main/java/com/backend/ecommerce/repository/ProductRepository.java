package com.backend.ecommerce.repository;

import com.backend.ecommerce.entity.Product;
import io.vertx.core.AsyncResult;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.jdbc.JDBCClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

public class ProductRepository {

    private final JDBCClient dbClient;

    public ProductRepository(JDBCClient dbClient) {
        this.dbClient = dbClient;
    }

    public void findAll(Handler<AsyncResult<List<Product>>> handler) {
        dbClient.query("SELECT * FROM products", res -> {
            if (res.succeeded()) {
                List<Product> products = res.result().getRows().stream()
                        .map(this::rowToProduct)
                        .collect(Collectors.toList());
                handler.handle(Future.succeededFuture(products));
            } else {
                handler.handle(Future.failedFuture(res.cause()));
            }
        });
    }

    public void findById(Long id, Handler<AsyncResult<Product>> handler) {
        dbClient.queryWithParams(
                "SELECT * FROM products WHERE id = ?",
                new JsonArray().add(id),
                res -> {
                    if (res.succeeded() && !res.result().getRows().isEmpty()) {
                        Product product = rowToProduct(res.result().getRows().get(0));
                        handler.handle(Future.succeededFuture(product));
                    } else if (res.succeeded()) {
                        handler.handle(Future.succeededFuture(null));
                    } else {
                        handler.handle(Future.failedFuture(res.cause()));
                    }
                });
    }

    private Product rowToProduct(JsonObject row) {
        return Product.builder()
                .id(row.getLong("id"))
                .name(row.getString("name"))
                .description(row.getString("description"))
                .price(BigDecimal.valueOf(row.getDouble("price")))
                .image(row.getString("image"))
                .stock(row.getInteger("stock"))
                .build();
    }
}
