package com.example.order.event;

import com.example.order.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InventoryReservationResultEvent {

    private Long orderId;

    private OrderStatus status;

    private List<ReservedItemEvent> items;

    private String message;
}