package com.example.inventory.dto;

import com.example.inventory.enums.OrderStatus;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderRequest {

    private Long orderId;
    private Long UserId;
    private List<RequestedProductDTO> requestedProducts;

}