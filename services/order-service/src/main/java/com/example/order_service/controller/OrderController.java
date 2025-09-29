package com.example.order_service.controller;

import com.example.order_service.dto.OrderDetailDto;
import com.example.order_service.service.OrderService;
import com.example.order_service.dto.OrderResponseDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @PostMapping("/place")
    public Mono<ResponseEntity<Object>> placeOrder(@RequestHeader("Authorization") String authToken) {
        return orderService.placeOrder(authToken)
                .map(response -> {
                    if (response instanceof OrderDetailDto) {
                        return ResponseEntity.ok(response);
                    } else if (response instanceof OrderResponseDto) {
                        return ResponseEntity.ok(response);
                    } else {
                        OrderResponseDto error = new OrderResponseDto();
                        error.setStatus("ERROR");
                        error.setMessage("Unexpected response type");
                        return ResponseEntity.status(500).body(error);
                    }
                });
    }
}