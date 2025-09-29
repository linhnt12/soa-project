package com.example.order_service.dto;

import lombok.Data;

@Data
public class UserDto {
    private Long id;
    private String username;
    private String phone;
    private String email;
    private String address;
}
