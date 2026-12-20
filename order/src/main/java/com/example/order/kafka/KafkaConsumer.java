package com.example.order.kafka;

import com.example.order.dto.OrderDTO;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumer {

    @KafkaListener(
            topics = "inventory.reserved",
            groupId = "order-service"
    )
    public void receiveResponse(OrderDTO orderDTO) {
        System.out.println(orderDTO.getOrderId().toString()+" received");
    }
    @KafkaListener(
            topics = "inventory.not_sufficient",
            groupId = "order-service"
    )
    public void receiveNotSufficient(OrderDTO orderDTO) {
        System.out.println(orderDTO.getOrderId().toString()+" received");
    }
    @KafkaListener(
            topics = "inventory.rejected",
            groupId = "order-service"
    )
    public void receiveRejected(OrderDTO orderDTO) {
        System.out.println(orderDTO.getOrderId().toString()+" rejected");
    }
}
