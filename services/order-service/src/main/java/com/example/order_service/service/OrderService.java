package com.example.order_service.service;

import com.example.order_service.dto.*;
import com.example.order_service.model.Order;
import com.example.order_service.model.OrderItem;
import com.example.order_service.model.StockCheckResult;
import com.example.order_service.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private WebClient webClient;

    @Value("${auth.service.url}")
    private String authServiceUrl;

    @Value("${cart.service.url}")
    private String cartServiceUrl;

    @Value("${product.service.url}")
    private String productServiceUrl;

    @Value("${email.service.url}")
    private String emailServiceUrl;

    public Mono<Object> placeOrder(String authToken) {
        OrderResponseDto errorResponse = new OrderResponseDto();

        // Bearer token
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

                    // Step 2: Get cart details from cart-service
                    return webClient.get()
                            .uri(cartServiceUrl + "/" + userId)
                            .retrieve()
                            .bodyToMono(CartDto.class)
                            .flatMap(cart -> {
                                if (cart == null || cart.getItems().isEmpty()) {
                                    errorResponse.setStatus("ERROR");
                                    errorResponse.setMessage("Cart is empty");
                                    return Mono.just(errorResponse);
                                }

                                // Step 3: Check stock for each product
                                List<Mono<StockCheckResult>> stockChecks = cart.getItems().stream()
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
                                                    System.out.println("Check-stock response for product " + item.getProductId() + ": " + response);
                                                    boolean available;
                                                    try {
                                                        available = Boolean.parseBoolean(response.trim());
                                                    } catch (Exception e) {
                                                        throw new RuntimeException("Invalid response format for product " + item.getProductId() + ": " + response);
                                                    }
                                                    return new StockCheckResult(item.getProductId(), available);
                                                })
                                                .retryWhen(Retry.fixedDelay(3, Duration.ofSeconds(2))
                                                        .filter(throwable -> throwable instanceof Exception)))
                                        .toList();

                                return Mono.zip(stockChecks, results -> {
                                    for (Object result : results) {
                                        StockCheckResult stockCheck = (StockCheckResult) result;
                                        if (!stockCheck.isAvailable()) {
                                            return new OrderResponseDto() {{
                                                setStatus("ERROR");
                                                setMessage("Product ID " + stockCheck.getProductId() + " is out of stock");
                                            }};
                                        }
                                    }
                                    return new Object();
                                }).flatMap(result -> {
                                    if (result instanceof OrderResponseDto) {
                                        return Mono.just(result);
                                    }

                                    // Step 4: Create and save order
                                    Order order = new Order();
                                    order.setUserId(userId);
                                    order.setCustomerName(user.getUsername());
                                    order.setCustomerPhone(user.getPhone());
                                    order.setCustomerAddress(user.getAddress());
                                    order.setCustomerEmail(user.getEmail());
                                    order.setOrderDate(LocalDateTime.now());
                                    order.setStatus("PLACED");

                                    List<OrderItem> orderItems = new ArrayList<>();
                                    for (CartItemDto item : cart.getItems()) {
                                        OrderItem orderItem = new OrderItem();
                                        orderItem.setProductId(item.getProductId());
                                        orderItem.setProductName(item.getProductName());
                                        orderItem.setQuantity(item.getQuantity());
                                        orderItem.setPrice(item.getPrice());
                                        orderItem.setImageUrl(item.getImageUrl());
                                        orderItems.add(orderItem);
                                    }
                                    order.setItems(orderItems);

                                    Order savedOrder = orderRepository.save(order);

                                    // Step 5: Reduce stock in product-service
                                    List<Mono<Void>> reduceStockCalls = cart.getItems().stream()
                                            .map(item -> webClient.post()
                                                    .uri(productServiceUrl + "/reduce-stock")
                                                    .header("Content-Type", "application/json")
                                                    .bodyValue(new StockCheckRequestDto() {{
                                                        setId(item.getProductId());
                                                        setQuantity(item.getQuantity());
                                                    }})
                                                    .retrieve()
                                                    .bodyToMono(Void.class)
                                                    .retryWhen(Retry.fixedDelay(3, Duration.ofSeconds(2))
                                                            .filter(throwable -> throwable instanceof Exception)))
                                            .toList();

                                    return Mono.when(reduceStockCalls)
                                            .then(webClient.post()
                                                    .uri(cartServiceUrl + "/" + userId + "/clear")
                                                    .retrieve()
                                                    .bodyToMono(Void.class))
                                            .then(Mono.defer(() -> {
                                                // Step 6: Send email (with retry and fallback)
                                                EmailDto emailDto = new EmailDto();
                                                emailDto.setTo(user.getEmail());
                                                emailDto.setSubject("Order Confirmation");
                                                emailDto.setContent("Your order with ID " + savedOrder.getId() + " has been placed successfully.");

                                                return webClient.post()
                                                        .uri(emailServiceUrl + "/send")
                                                        .header("Content-Type", "application/json")
                                                        .bodyValue(emailDto)
                                                        .retrieve()
                                                        .bodyToMono(Void.class)
                                                        .retryWhen(Retry.fixedDelay(3, Duration.ofSeconds(2))
                                                                .filter(throwable -> throwable instanceof Exception))
                                                        .doOnError(e -> System.out.println("Failed to send email for order " + savedOrder.getId() + ": " + e.getMessage()))
                                                        .onErrorResume(e -> Mono.empty());
                                            }))
                                            .then(Mono.just(new OrderDetailDto(savedOrder)));
                                });
                            });
                })
                .onErrorResume(e -> {
                    errorResponse.setStatus("ERROR");
                    errorResponse.setMessage("An error occurred: " + e.getMessage());
                    return Mono.just(errorResponse);
                });
    }
}