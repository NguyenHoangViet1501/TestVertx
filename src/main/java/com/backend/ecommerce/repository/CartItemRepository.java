package com.backend.ecommerce.repository;

import com.backend.ecommerce.entity.CartItem;
import io.vertx.core.AsyncResult;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.jdbc.JDBCClient;

import java.util.List;
import java.util.stream.Collectors;

public class CartItemRepository {

    private final JDBCClient dbClient;

    public CartItemRepository(JDBCClient dbClient) {
        this.dbClient = dbClient;
    }

    public void findAll(Handler<AsyncResult<List<CartItem>>> handler) {
        dbClient.query("SELECT * FROM cart_items", res -> {
            if (res.succeeded()) {
                List<CartItem> items = res.result().getRows().stream()
                        .map(this::rowToCartItem)
                        .collect(Collectors.toList());
                handler.handle(Future.succeededFuture(items));
            } else {
                handler.handle(Future.failedFuture(res.cause()));
            }
        });
    }

    public void findByProductId(Long productId, Handler<AsyncResult<CartItem>> handler) {
        dbClient.queryWithParams(
                "SELECT * FROM cart_items WHERE product_id = ?",
                new JsonArray().add(productId),
                res -> {
                    if (res.succeeded() && !res.result().getRows().isEmpty()) {
                        handler.handle(Future.succeededFuture(
                                rowToCartItem(res.result().getRows().get(0))));
                    } else if (res.succeeded()) {
                        handler.handle(Future.succeededFuture(null));
                    } else {
                        handler.handle(Future.failedFuture(res.cause()));
                    }
                });
    }

    public void save(CartItem item, Handler<AsyncResult<Void>> handler) {
        if (item.getId() == null) {
            // INSERT
            dbClient.updateWithParams(
                    "INSERT INTO cart_items (product_id, quantity) VALUES (?, ?)",
                    new JsonArray().add(item.getProductId()).add(item.getQuantity()),
                    res -> {
                        if (res.succeeded())
                            handler.handle(Future.succeededFuture());
                        else
                            handler.handle(Future.failedFuture(res.cause()));
                    });
        } else {
            // UPDATE
            dbClient.updateWithParams(
                    "UPDATE cart_items SET quantity = ? WHERE id = ?",
                    new JsonArray().add(item.getQuantity()).add(item.getId()),
                    res -> {
                        if (res.succeeded())
                            handler.handle(Future.succeededFuture());
                        else
                            handler.handle(Future.failedFuture(res.cause()));
                    });
        }
    }

    public void deleteByProductId(Long productId, Handler<AsyncResult<Void>> handler) {
        dbClient.updateWithParams(
                "DELETE FROM cart_items WHERE product_id = ?",
                new JsonArray().add(productId),
                res -> {
                    if (res.succeeded())
                        handler.handle(Future.succeededFuture());
                    else
                        handler.handle(Future.failedFuture(res.cause()));
                });
    }

    public void existsByProductId(Long productId, Handler<AsyncResult<Boolean>> handler) {
        dbClient.queryWithParams(
                "SELECT COUNT(*) as cnt FROM cart_items WHERE product_id = ?",
                new JsonArray().add(productId),
                res -> {
                    if (res.succeeded()) {
                        int count = res.result().getRows().get(0).getInteger("cnt");
                        handler.handle(Future.succeededFuture(count > 0));
                    } else {
                        handler.handle(Future.failedFuture(res.cause()));
                    }
                });
    }

    private CartItem rowToCartItem(JsonObject row) {
        return CartItem.builder()
                .id(row.getLong("id"))
                .productId(row.getLong("product_id"))
                .quantity(row.getInteger("quantity"))
                .build();
    }
}
