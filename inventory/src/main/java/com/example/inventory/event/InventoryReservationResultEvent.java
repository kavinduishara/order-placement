package com.example.inventory.event;

import com.example.order.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InventoryReservationResultEvent {

    private Long orderId;

    private OrderStatus status;

    private List<ReservedItemEvent> items;

    private String message;
}