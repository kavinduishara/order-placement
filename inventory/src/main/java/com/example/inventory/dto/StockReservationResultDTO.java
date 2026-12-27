package com.example.inventory.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockReservationResultDTO {

    private Long productId;
    private Integer requestedQuantity;
    private Integer availableQuantityBeforeReservation;
    private boolean sufficient;
    private String message;
}