package com.example.cart_service.dto;

import lombok.Data;
import java.util.List;

@Data
public class CartDto {
    private Long userId;
    private List<CartItemDto> items;
}