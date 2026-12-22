package com.example.order.kafka;

import com.example.order.dto.OrderDTO;
import com.example.order.event.InventoryReservationResultEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumer {

    @KafkaListener(
            topics = "inventory.reserved",
            groupId = "order-service"
    )
    public void receiveResponse(InventoryReservationResultEvent inventoryReservationResultEvent) {
        System.out.println(inventoryReservationResultEvent.toString()+" received");
    }
    @KafkaListener(
            topics = "inventory.not_sufficient",
            groupId = "order-service"
    )
    public void receiveNotSufficient(InventoryReservationResultEvent inventoryReservationResultEvent) {
        System.out.println(inventoryReservationResultEvent.toString()+" received");
    }
    @KafkaListener(
            topics = "inventory.rejected",
            groupId = "order-service"
    )
    public void receiveRejected(InventoryReservationResultEvent inventoryReservationResultEvent) {
        System.out.println(inventoryReservationResultEvent.toString()+" rejected");
    }
}
