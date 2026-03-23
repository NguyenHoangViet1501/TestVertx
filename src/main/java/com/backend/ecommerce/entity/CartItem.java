package com.backend.ecommerce.entity;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CartItem {
    Long id;
    Long productId; // Thay @ManyToOne Product product bang foreign key ID
    Integer quantity;
}
