package com.example.cart_service.model;

import lombok.Data;

@Data
public class StockCheckResult {
    private final Long productId;
    private final boolean available;

    public StockCheckResult(Long productId, boolean available) {
        this.productId = productId;
        this.available = available;
    }
}
