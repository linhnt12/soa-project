package com.example.order_service.model;

import lombok.Data;

@Data
public class StockCheckResult {
    private final Long productId;
    private final boolean available;
}
