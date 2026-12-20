package com.example.inventory.kafka;

import com.example.inventory.dto.OrderDTO;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducer {
    private final KafkaTemplate<String,OrderDTO> kafkaTemplate;

    public KafkaProducer(KafkaTemplate<String, OrderDTO> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendInventoryNotSufficient(OrderDTO order) {
        kafkaTemplate.send(
                "inventory.not_sufficient",
                order.getOrderId().toString(),
                order
        );
    }
    public void sendInventoryReserved(OrderDTO order) {
        kafkaTemplate.send(
                "inventory.reserved",
                order.getOrderId().toString(),
                order
        );
    }
    public void sendInventoryRejected(OrderDTO order) {
        kafkaTemplate.send(
                "inventory.rejected",
                order.getOrderId().toString(),
                order
        );
    }
}
