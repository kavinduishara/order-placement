package com.example.order.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StockReservationResultDTO {

    private Long productId;
    private Integer requestedQuantity;
    private Integer availableQuantity;
    private boolean sufficient;
    private String message;
}