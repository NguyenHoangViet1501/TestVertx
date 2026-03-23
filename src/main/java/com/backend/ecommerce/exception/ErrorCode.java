package com.backend.ecommerce.exception;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized error", 500),
    PRODUCT_NOT_FOUND(1001, "Product not found", 404),
    PRODUCT_OUT_OF_STOCK(1002, "Product is out of stock", 400),
    INVALID_QUANTITY(1003, "Requested quantity exceeds available stock", 400),
    CART_ITEM_NOT_FOUND(1004, "Cart item not found", 404),
    INVALID_REQUEST(1005, "Invalid request", 400);

    int code;
    String message;
    int httpStatus;
}
