package com.example.order.kafka;

import com.example.order.dto.OrderDTO;
import com.example.order.event.InventoryReservationResultEvent;
import com.example.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumer {

    private final OrderService orderService;

    public KafkaConsumer(OrderService orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(
            topics = "inventory.reserved",
            groupId = "order-service"
    )
    public void receiveResponse(InventoryReservationResultEvent inventoryReservationResultEvent) {
        orderService.saveOrder(inventoryReservationResultEvent);
    }

}
