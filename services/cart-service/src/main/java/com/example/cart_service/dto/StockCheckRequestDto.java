package com.example.cart_service.dto;

import lombok.Data;

@Data
public class StockCheckRequestDto {
    private Long id;
    private Integer quantity;
}
