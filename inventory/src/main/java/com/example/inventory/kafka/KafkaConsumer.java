package com.example.inventory.kafka;

import com.example.inventory.dto.OrderDTO;
import com.example.inventory.event.OrderCreatedEvent;
import com.example.inventory.service.InventoryService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumer {

    private final InventoryService inventoryService;
    public KafkaConsumer(InventoryService inventoryService){
        this.inventoryService = inventoryService;
    }

    @KafkaListener(
            topics = "orders.created",
            groupId = "inventory-service"
    )
    public void receiveResponse(OrderCreatedEvent orderCreatedEvent) {
        System.out.println(orderCreatedEvent.toString()+ " Got the order");
        inventoryService.reserveProducts(orderCreatedEvent);
    }
}
