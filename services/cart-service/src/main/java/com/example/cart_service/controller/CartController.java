package com.example.cart_service.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.cart_service.dto.AddToCartRequestWrapperDto;
import com.example.cart_service.dto.CartDto;
import com.example.cart_service.dto.CartResponseDto;
import com.example.cart_service.service.CartService;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @GetMapping("/{userId}")
    public Mono<ResponseEntity<CartDto>> getCart(@PathVariable Long userId) {
        return cartService.getCart(userId)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @PostMapping("/add")
    public Mono<ResponseEntity<CartResponseDto>> addToCart(
            @RequestBody AddToCartRequestWrapperDto request,
            @RequestHeader("Authorization") String authToken) {
        return cartService.addToCart(request.getItems(), authToken)
                .map(response -> {
                    if ("ERROR".equals(response.getStatus())) {
                        return ResponseEntity.badRequest().body(response);
                    }
                    return ResponseEntity.ok(response);
                });
    }
    
    @PostMapping("/{userId}/clear")
    public Mono<ResponseEntity<Void>> clearCart(@PathVariable Long userId) {
        return cartService.clearCart(userId)
                .then(Mono.just(ResponseEntity.ok().build()));
    }

}