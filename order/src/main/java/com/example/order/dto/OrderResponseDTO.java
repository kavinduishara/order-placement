package com.example.order.dto;

import com.example.order.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderResponseDTO {
    private Long orderId;
    private Long userId;
    private OrderStatus orderStatus;
    private List<OrderItemResponseDTO> items;
}