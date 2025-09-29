package com.example.order_service.dto;

import lombok.Data;

@Data
public class CartItemDto {
    private Long productId;
    private String productName;
    private Integer quantity;
    private Double price;
    private String imageUrl;
}