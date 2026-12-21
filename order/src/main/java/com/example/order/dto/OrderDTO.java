package com.example.order.dto;

import com.example.order.enums.OrderStatus;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderDTO {

    private Long orderId;
    private Long UserId;
    private List<RequestedProductDTO> requestedProducts;
    private OrderStatus orderStatus;
    private List<StockReservationResultDTO> reservationResults;

}