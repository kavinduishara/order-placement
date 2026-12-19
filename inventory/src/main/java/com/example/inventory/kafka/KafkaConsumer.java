package com.example.inventory.kafka;

import com.example.inventory.dto.OrderDTO;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumer {

    @KafkaListener(
            topics = "orders.created",
            groupId = "inventory-service"
    )
    public void receiveResponse(OrderDTO orderDTO) {

        String message = orderDTO.getOrderId() + " Got the order";

        System.out.println(message);
    }
}
