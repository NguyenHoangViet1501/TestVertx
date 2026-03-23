package com.backend.ecommerce.handler;

import com.backend.ecommerce.dto.response.ProductResponse;
import com.backend.ecommerce.entity.Product;
import com.backend.ecommerce.exception.ErrorCode;
import com.backend.ecommerce.repository.ProductRepository;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;

import java.util.List;
import java.util.stream.Collectors;

public class ProductHandler {

    private final ProductRepository productRepository;

    public ProductHandler(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * GET /api/products - Lay danh sach tat ca san pham
     */
    public void getAllProducts(RoutingContext ctx) {
        productRepository.findAll(res -> {
            if (res.succeeded()) {
                List<ProductResponse> dtoList = res.result().stream()
                        .map(this::toProductResponse)
                        .collect(Collectors.toList());

                JsonArray resultArray = new JsonArray();
                dtoList.forEach(dto -> resultArray.add(JsonObject.mapFrom(dto)));

                sendSuccess(ctx, "Products retrieved successfully", resultArray);
            } else {
                sendServerError(ctx, res.cause());
            }
        });
    }

    /**
     * GET /api/products/:id - Lay chi tiet san pham theo ID
     */
    public void getProductById(RoutingContext ctx) {
        String idParam = ctx.pathParam("id");
        Long id;
        try {
            id = Long.parseLong(idParam);
        } catch (NumberFormatException e) {
            sendError(ctx, ErrorCode.INVALID_REQUEST, "Invalid product ID");
            return;
        }

        productRepository.findById(id, res -> {
            if (res.succeeded()) {
                if (res.result() == null) {
                    sendError(ctx, ErrorCode.PRODUCT_NOT_FOUND, "Product not found");
                    return;
                }

                ProductResponse dto = toProductResponse(res.result());
                sendSuccess(ctx, "Product retrieved successfully",
                        JsonObject.mapFrom(dto));
            } else {
                sendServerError(ctx, res.cause());
            }
        });
    }

    // ======= Mapping Entity -> DTO =======

    private ProductResponse toProductResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .image(product.getImage())
                .stock(product.getStock())
                .build();
    }

    // ======= Response Helpers =======

    private void sendSuccess(RoutingContext ctx, String message, Object result) {
        JsonObject response = new JsonObject()
                .put("code", 1000)
                .put("success", true)
                .put("message", message)
                .put("result", result);

        ctx.response()
                .putHeader("Content-Type", "application/json")
                .setStatusCode(200)
                .end(response.encode());
    }

    private void sendError(RoutingContext ctx, ErrorCode ec, String message) {
        ctx.response()
                .putHeader("Content-Type", "application/json")
                .setStatusCode(ec.getHttpStatus())
                .end(new JsonObject()
                        .put("code", ec.getCode())
                        .put("success", false)
                        .put("message", message)
                        .encode());
    }

    private void sendServerError(RoutingContext ctx, Throwable cause) {
        ctx.response()
                .putHeader("Content-Type", "application/json")
                .setStatusCode(500)
                .end(new JsonObject()
                        .put("code", 9999)
                        .put("success", false)
                        .put("message", "Internal server error: " + cause.getMessage())
                        .encode());
    }
}
