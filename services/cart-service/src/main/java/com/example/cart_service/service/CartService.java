package com.example.cart_service.service;

import com.example.cart_service.dto.*;
import com.example.cart_service.model.Cart;
import com.example.cart_service.model.CartItem;
import com.example.cart_service.model.StockCheckResult;
import com.example.cart_service.repository.CartRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartService {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private WebClient webClient;

    @Value("${auth.service.url}")
    private String authServiceUrl;

    @Value("${product.service.url}")
    private String productServiceUrl;

    public Mono<CartDto> getCart(Long userId) {
        return Mono.justOrEmpty(cartRepository.findByUserId(userId))
                .map(cart -> {
                    CartDto cartDto = new CartDto();
                    cartDto.setUserId(cart.getUserId());
                    List<CartItemDto> items = cart.getItems().stream()
                            .map(item -> {
                                CartItemDto itemDto = new CartItemDto();
                                itemDto.setProductId(item.getProductId());
                                itemDto.setProductName(item.getProductName());
                                itemDto.setQuantity(item.getQuantity());
                                itemDto.setPrice(item.getPrice());
                                itemDto.setImageUrl(item.getImageUrl());
                                return itemDto;
                            })
                            .toList();
                    cartDto.setItems(items);
                    return cartDto;
                })
                .switchIfEmpty(Mono.just(new CartDto() {
                    {
                        setUserId(userId);
                        setItems(new ArrayList<>());
                    }
                }));
    }

    public Mono<CartResponseDto> addToCart(List<AddToCartRequestDto> items, String authToken) {
        CartResponseDto errorResponse = new CartResponseDto();

        // Validate items
        if (items == null || items.isEmpty()) {
            errorResponse.setStatus("ERROR");
            errorResponse.setMessage("No items provided");
            return Mono.just(errorResponse);
        }

        // Xử lý Bearer token
        String token = authToken != null && authToken.startsWith("Bearer ")
                ? authToken.substring(7)
                : authToken;

        // Step 1: Validate user and get user details from auth-service
        return webClient.get()
                .uri(authServiceUrl + "/validate")
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .bodyToMono(UserDto.class)
                .flatMap(user -> {
                    if (user == null || user.getId() == null) {
                        errorResponse.setStatus("ERROR");
                        errorResponse.setMessage("Invalid user or insufficient permissions");
                        return Mono.just(errorResponse);
                    }

                    Long userId = user.getId();

                    // Step 2: Find or create cart
                    Cart cart = cartRepository.findByUserId(userId).orElseGet(() -> {
                        Cart newCart = new Cart();
                        newCart.setUserId(userId);
                        newCart.setItems(new ArrayList<>());
                        return newCart;
                    });

                    // Step 3: Process each item in the request
                    List<Mono<ProductDto>> productMonos = items.stream()
                            .map(item -> webClient.get()
                                    .uri(productServiceUrl + "/" + item.getProductId())
                                    .retrieve()
                                    .bodyToMono(ProductDto.class))
                            .toList();

                    return Mono.zip(productMonos, results -> {
                        for (int i = 0; i < results.length; i++) {
                            ProductDto product = (ProductDto) results[i];
                            AddToCartRequestDto item = items.get(i);

                            if (product == null || product.getId() == null) {
                                return new CartResponseDto() {
                                    {
                                        setStatus("ERROR");
                                        setMessage("Product ID " + item.getProductId() + " not found");
                                    }
                                };
                            }
                        }
                        return items; // Proceed with items if all products are valid
                    }).flatMap(validItems -> {
                        if (validItems instanceof CartResponseDto) {
                            return Mono.just((CartResponseDto) validItems);
                        }

                        // Step 4: Check stock for each item
                        List<Mono<StockCheckResult>> stockChecks = items.stream()
                                .map(item -> webClient.post()
                                        .uri(productServiceUrl + "/check-stock")
                                        .header("Content-Type", "application/json")
                                        .bodyValue(new StockCheckRequestDto() {{
                                            setId(item.getProductId());
                                            setQuantity(item.getQuantity());
                                        }})
                                        .retrieve()
                                        .bodyToMono(String.class)
                                        .map(response -> {
                                            boolean available;
                                            try {
                                                available = Boolean.parseBoolean(response.trim());
                                            } catch (Exception e) {
                                                throw new RuntimeException("Invalid stock response for product " + item.getProductId() + ": " + response);
                                            }
                                            return new StockCheckResult(item.getProductId(), available);
                                        })
                                        .retryWhen(Retry.fixedDelay(3, Duration.ofSeconds(5))
                                                .filter(throwable -> throwable instanceof Exception)
                                                .doBeforeRetry(signal -> System.out.println("Retrying check-stock for product " + item.getProductId() + ": " + signal.failure().getMessage()))))
                                .toList();

                        return Mono.zip(stockChecks, stockResults -> {
                            for (Object result : stockResults) {
                                StockCheckResult stockCheck = (StockCheckResult) result;
                                if (!stockCheck.isAvailable()) {
                                    return new CartResponseDto() {{
                                        setStatus("ERROR");
                                        setMessage("Product ID " + stockCheck.getProductId() + " is out of stock or insufficient quantity");
                                    }};
                                }
                            }
                            return new Object(); // Proceed if all items are in stock
                        }).flatMap(stockResult -> {
                            if (stockResult instanceof CartResponseDto) {
                                return Mono.just((CartResponseDto) stockResult);
                            }

                            // Step 5: Fetch product details again for price and name (to avoid stale data)
                            List<Mono<ProductDto>> productDetailMonos = items.stream()
                                    .map(item -> webClient.get()
                                            .uri(productServiceUrl + "/" + item.getProductId())
                                            .retrieve()
                                            .bodyToMono(ProductDto.class))
                                    .toList();

                            return Mono.zip(productDetailMonos, productResults -> {
                                for (int i = 0; i < productResults.length; i++) {
                                    ProductDto product = (ProductDto) productResults[i];
                                    AddToCartRequestDto item = items.get(i);

                                    // Step 6: Add or update cart item
                                    CartItem cartItem = cart.getItems().stream()
                                            .filter(ci -> ci.getProductId().equals(item.getProductId()))
                                            .findFirst()
                                            .orElseGet(() -> {
                                                CartItem newItem = new CartItem();
                                                newItem.setProductId(item.getProductId());
                                                newItem.setProductName(product.getName());
                                                newItem.setPrice(product.getPrice());
                                                newItem.setImageUrl(product.getImageUrl());
                                                newItem.setQuantity(0);
                                                cart.getItems().add(newItem);
                                                return newItem;
                                            });

                                    cartItem.setQuantity(cartItem.getQuantity() + item.getQuantity());
                                }
                                return new Object(); // Placeholder to proceed
                            }).flatMap(result -> {
                                // Step 7: Save cart
                                cartRepository.save(cart);

                                return Mono.just(new CartResponseDto() {
                                    {
                                        setStatus("SUCCESS");
                                        setMessage("Products added to cart successfully");
                                    }
                                });
                            });
                        });
                    });
                })
                .onErrorResume(e -> {
                    errorResponse.setStatus("ERROR");
                    errorResponse.setMessage("An error occurred: " + e.getMessage());
                    return Mono.just(errorResponse);
                });
    }

    public Mono<Void> clearCart(Long userId) {
        return Mono.justOrEmpty(cartRepository.findByUserId(userId))
                .doOnNext(cart -> cartRepository.delete(cart))
                .then();
    }
}