package com.example.order_service.dto;

import lombok.Data;

@Data
public class OrderResponseDto {
    private String status;
    private String message;
    private Long orderId;
}