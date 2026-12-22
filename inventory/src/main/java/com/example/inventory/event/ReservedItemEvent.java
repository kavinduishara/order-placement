package com.example.inventory.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservedItemEvent {
    private Long productId;
    private Integer requestedQuantity;
    private Integer availableQuantity;
    private boolean sufficient;
    private String message;
}