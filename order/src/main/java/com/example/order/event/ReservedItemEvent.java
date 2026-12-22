package com.example.order.event;

import com.example.order.entity.Order;
import com.example.order.entity.OrderItem;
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
    private BigDecimal unitPrice;
    private boolean sufficient;
    private String message;

    public OrderItem toEntity(Order order){
        return new OrderItem(null,order,productId,unitPrice,requestedQuantity,availableQuantity,sufficient);
    }
}