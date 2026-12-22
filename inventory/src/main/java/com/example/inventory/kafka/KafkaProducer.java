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

    public void sendInventoryNotSufficient(InventoryReservationResultEvent inventoryReservationResultEvent) {
        kafkaTemplate.send(
                "inventory.not_sufficient",
                inventoryReservationResultEvent.toString(),
                inventoryReservationResultEvent
        );
    }
    public void sendInventoryReserved(InventoryReservationResultEvent inventoryReservationResultEvent) {
        kafkaTemplate.send(
                "inventory.reserved",
                inventoryReservationResultEvent.toString(),
                inventoryReservationResultEvent
        );
    }
    public void sendInventoryRejected(InventoryReservationResultEvent inventoryReservationResultEvent) {
        kafkaTemplate.send(
                "inventory.rejected",
                inventoryReservationResultEvent.toString(),
                inventoryReservationResultEvent
        );
    }
}
