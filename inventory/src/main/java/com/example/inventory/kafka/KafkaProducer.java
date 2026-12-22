package com.example.inventory.kafka;

import com.example.inventory.dto.OrderDTO;
import com.example.inventory.event.InventoryReservationResultEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducer {
    private final KafkaTemplate<String,InventoryReservationResultEvent> kafkaTemplate;

    public KafkaProducer(KafkaTemplate<String, InventoryReservationResultEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendInventoryReserved(InventoryReservationResultEvent inventoryReservationResultEvent) {
        kafkaTemplate.send(
                "inventory.reserved",
                inventoryReservationResultEvent.toString(),
                inventoryReservationResultEvent
        );
    }
}
