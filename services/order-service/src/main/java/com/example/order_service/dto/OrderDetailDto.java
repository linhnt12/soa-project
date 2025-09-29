package com.example.order_service.dto;

import com.example.order_service.model.Order;
import com.example.order_service.service.OrderService;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class OrderDetailDto {
    private Long id;
    private Long userId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private String customerAddress;
    private LocalDateTime orderDate;
    private String status;
    private List<OrderItemDto> items;

    public OrderDetailDto(Order order) {
        this.id = order.getId();
        this.userId = order.getUserId();
        this.customerName = order.getCustomerName();
        this.customerEmail = order.getCustomerEmail();
        this.customerPhone = order.getCustomerPhone();
        this.customerAddress = order.getCustomerAddress();
        this.orderDate = order.getOrderDate();
        this.status = order.getStatus();
        this.items = order.getItems().stream()
                .map(item -> new OrderItemDto(
                        item.getProductId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getPrice(),
                        item.getImageUrl()
                ))
                .collect(Collectors.toList());
    }
}
