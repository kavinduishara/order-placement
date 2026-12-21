package com.example.inventory.dto;

import com.example.inventory.enums.OrderStatus;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderDTO {

    private Long orderId;
    private List<RequestedProductDTO> requestedProducts;
    private OrderStatus orderStatus;
    private List<StockReservationResultDTO> reservationResults;
}