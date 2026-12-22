package com.example.order.kafka;


import com.example.order.event.OrderCreatedEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducer {

    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    public KafkaProducer(KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendOrderCreated(OrderCreatedEvent orderCreatedEvent) {
        kafkaTemplate.send(
                "orders.created",
                orderCreatedEvent.getOrderId().toString(),
                orderCreatedEvent
        );
    }
}