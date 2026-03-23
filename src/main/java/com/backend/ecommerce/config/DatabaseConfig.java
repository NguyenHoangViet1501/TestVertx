package com.backend.ecommerce.config;

import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.jdbc.JDBCClient;

public class DatabaseConfig {

    public static JDBCClient create(Vertx vertx, JsonObject config) {
        JsonObject dbConfig = new JsonObject()
                .put("url", config.getString("db.url"))
                .put("driver_class", config.getString("db.driver_class"))
                .put("user", config.getString("db.user"))
                .put("password", config.getString("db.password"))
                .put("max_pool_size", config.getInteger("db.max_pool_size", 10));

        return JDBCClient.createShared(vertx, dbConfig);
    }
}
