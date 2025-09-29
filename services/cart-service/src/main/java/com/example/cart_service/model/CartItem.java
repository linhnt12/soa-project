package com.example.cart_service.model;

import jakarta.persistence.Embeddable;
import lombok.Data;

@Embeddable
@Data
public class CartItem {
    private Long productId;
    private String productName;
    private Integer quantity;
    private Double price;
    private String imageUrl;
}