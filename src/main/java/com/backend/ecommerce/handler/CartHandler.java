package com.backend.ecommerce.handler;

import com.backend.ecommerce.entity.CartItem;
import com.backend.ecommerce.entity.Product;
import com.backend.ecommerce.exception.ErrorCode;
import com.backend.ecommerce.repository.CartItemRepository;
import com.backend.ecommerce.repository.ProductRepository;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;

import java.math.BigDecimal;
import java.util.List;

public class CartHandler {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public CartHandler(CartItemRepository cartItemRepository,
            ProductRepository productRepository) {
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
    }

    /**
     * POST /api/cart - Them san pham vao gio hang
     */
    public void addToCart(RoutingContext ctx) {
        JsonObject body = ctx.getBodyAsJson();

        // Validation thu cong (thay the @Valid)
        if (body == null || body.getLong("productId") == null
                || body.getInteger("quantity") == null) {
            sendError(ctx, ErrorCode.INVALID_REQUEST, "productId and quantity are required");
            return;
        }

        Long productId = body.getLong("productId");
        Integer quantity = body.getInteger("quantity");

        if (quantity <= 0) {
            sendError(ctx, ErrorCode.INVALID_REQUEST, "Quantity must be greater than 0");
            return;
        }

        productRepository.findById(productId, productRes -> {
            if (productRes.failed()) {
                sendServerError(ctx, productRes.cause());
                return;
            }

            Product product = productRes.result();
            if (product == null) {
                sendError(ctx, ErrorCode.PRODUCT_NOT_FOUND, "Product not found");
                return;
            }
            if (product.getStock() == 0) {
                sendError(ctx, ErrorCode.PRODUCT_OUT_OF_STOCK, "Product is out of stock");
                return;
            }

            cartItemRepository.findByProductId(productId, cartRes -> {
                if (cartRes.failed()) {
                    sendServerError(ctx, cartRes.cause());
                    return;
                }

                CartItem existing = cartRes.result();
                if (existing != null) {
                    // San pham da co trong gio -> cong them so luong
                    int newQty = existing.getQuantity() + quantity;
                    if (newQty > product.getStock()) {
                        sendError(ctx, ErrorCode.INVALID_QUANTITY,
                                String.format("Requested quantity (%d) exceeds available stock (%d) for product '%s'",
                                        newQty, product.getStock(), product.getName()));
                        return;
                    }
                    existing.setQuantity(newQty);
                    cartItemRepository.save(existing, saveRes -> {
                        if (saveRes.succeeded())
                            buildAndSendCartResponse(ctx, "Product added to cart successfully");
                        else
                            sendServerError(ctx, saveRes.cause());
                    });
                } else {
                    // San pham chua co trong gio -> tao moi
                    if (quantity > product.getStock()) {
                        sendError(ctx, ErrorCode.INVALID_QUANTITY,
                                String.format("Requested quantity (%d) exceeds available stock (%d) for product '%s'",
                                        quantity, product.getStock(), product.getName()));
                        return;
                    }
                    CartItem newItem = CartItem.builder()
                            .productId(productId)
                            .quantity(quantity)
                            .build();
                    cartItemRepository.save(newItem, saveRes -> {
                        if (saveRes.succeeded())
                            buildAndSendCartResponse(ctx, "Product added to cart successfully");
                        else
                            sendServerError(ctx, saveRes.cause());
                    });
                }
            });
        });
    }

    /**
     * GET /api/cart - Xem gio hang
     */
    public void getCart(RoutingContext ctx) {
        buildAndSendCartResponse(ctx, "Cart retrieved successfully");
    }

    /**
     * DELETE /api/cart/:productId - Xoa san pham khoi gio hang
     */
    public void removeFromCart(RoutingContext ctx) {
        Long productId;
        try {
            productId = Long.parseLong(ctx.pathParam("productId"));
        } catch (NumberFormatException e) {
            sendError(ctx, ErrorCode.INVALID_REQUEST, "Invalid product ID");
            return;
        }

        cartItemRepository.existsByProductId(productId, existsRes -> {
            if (existsRes.failed()) {
                sendServerError(ctx, existsRes.cause());
                return;
            }
            if (!existsRes.result()) {
                sendError(ctx, ErrorCode.CART_ITEM_NOT_FOUND, "Cart item not found");
                return;
            }
            cartItemRepository.deleteByProductId(productId, delRes -> {
                if (delRes.succeeded()) {
                    sendSuccess(ctx, "Product removed from cart successfully", null);
                } else {
                    sendServerError(ctx, delRes.cause());
                }
            });
        });
    }

    /**
     * PUT /api/cart/:productId - Cap nhat so luong san pham trong gio hang
     */
    public void updateCartItemQuantity(RoutingContext ctx) {
        Long productId;
        try {
            productId = Long.parseLong(ctx.pathParam("productId"));
        } catch (NumberFormatException e) {
            sendError(ctx, ErrorCode.INVALID_REQUEST, "Invalid product ID");
            return;
        }

        JsonObject body = ctx.getBodyAsJson();
        if (body == null || body.getInteger("quantity") == null) {
            sendError(ctx, ErrorCode.INVALID_REQUEST, "quantity is required");
            return;
        }
        Integer quantity = body.getInteger("quantity");
        if (quantity <= 0) {
            sendError(ctx, ErrorCode.INVALID_REQUEST, "Quantity must be greater than 0");
            return;
        }

        cartItemRepository.findByProductId(productId, cartRes -> {
            if (cartRes.failed()) {
                sendServerError(ctx, cartRes.cause());
                return;
            }
            if (cartRes.result() == null) {
                sendError(ctx, ErrorCode.CART_ITEM_NOT_FOUND, "Cart item not found");
                return;
            }

            CartItem cartItem = cartRes.result();
            productRepository.findById(cartItem.getProductId(), productRes -> {
                if (productRes.failed()) {
                    sendServerError(ctx, productRes.cause());
                    return;
                }

                Product product = productRes.result();
                if (product.getStock() == 0) {
                    sendError(ctx, ErrorCode.PRODUCT_OUT_OF_STOCK, "Product is out of stock");
                    return;
                }
                if (quantity > product.getStock()) {
                    sendError(ctx, ErrorCode.INVALID_QUANTITY,
                            String.format("Requested quantity (%d) exceeds available stock (%d) for product '%s'",
                                    quantity, product.getStock(), product.getName()));
                    return;
                }

                cartItem.setQuantity(quantity);
                cartItemRepository.save(cartItem, saveRes -> {
                    if (saveRes.succeeded())
                        buildAndSendCartResponse(ctx, "Cart item updated successfully");
                    else
                        sendServerError(ctx, saveRes.cause());
                });
            });
        });
    }

    // ======= Build Cart Response (giong CartServiceImpl.buildCartResponse) =======

    private void buildAndSendCartResponse(RoutingContext ctx, String message) {
        cartItemRepository.findAll(cartRes -> {
            if (cartRes.failed()) {
                sendServerError(ctx, cartRes.cause());
                return;
            }

            List<CartItem> items = cartRes.result();
            if (items.isEmpty()) {
                JsonObject result = new JsonObject()
                        .put("items", new JsonArray())
                        .put("totalPrice", 0);
                sendSuccess(ctx, message, result);
                return;
            }

            // Lay tat ca product de map thong tin
            productRepository.findAll(productRes -> {
                if (productRes.failed()) {
                    sendServerError(ctx, productRes.cause());
                    return;
                }

                java.util.Map<Long, Product> productMap = new java.util.HashMap<>();
                for (Product p : productRes.result()) {
                    productMap.put(p.getId(), p);
                }

                JsonArray itemsArray = new JsonArray();
                BigDecimal totalPrice = BigDecimal.ZERO;

                for (CartItem item : items) {
                    Product p = productMap.get(item.getProductId());
                    if (p != null) {
                        BigDecimal subtotal = p.getPrice()
                                .multiply(BigDecimal.valueOf(item.getQuantity()));
                        totalPrice = totalPrice.add(subtotal);

                        itemsArray.add(new JsonObject()
                                .put("productId", p.getId())
                                .put("productName", p.getName())
                                .put("productImage", p.getImage())
                                .put("price", p.getPrice().doubleValue())
                                .put("quantity", item.getQuantity())
                                .put("subtotal", subtotal.doubleValue()));
                    }
                }

                JsonObject result = new JsonObject()
                        .put("items", itemsArray)
                        .put("totalPrice", totalPrice.doubleValue());
                sendSuccess(ctx, message, result);
            });
        });
    }

    // ======= Response Helpers =======

    private void sendSuccess(RoutingContext ctx, String message, Object result) {
        JsonObject response = new JsonObject()
                .put("code", 1000)
                .put("success", true)
                .put("message", message);
        if (result != null)
            response.put("result", result);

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
