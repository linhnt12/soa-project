package com.example.order_service.dto;

import lombok.Data;

@Data
public class StockCheckRequestDto {
    private Long id;
    private Integer quantity;
}
