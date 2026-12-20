package com.example.order.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderDTO {

    private Long orderId;
    private Long UserId;
    private List<RequestedProductDTO> requestedProducts;
    private OrderStatus orderStatus;
    private List<StockReservationResultDTO> reservationResults;

}