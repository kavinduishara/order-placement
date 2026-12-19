package com.example.order.service;

import com.example.order.dto.OrderDTO;
import com.example.order.kafka.KafkaProducer;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final KafkaProducer kafkaProducer;

    OrderService(KafkaProducer kafkaProducer){
        this.kafkaProducer=kafkaProducer;
    }
    public ResponseEntity<OrderDTO> addOrder(OrderDTO orderDTO)
    {
        kafkaProducer.sendOrderCreated(orderDTO);
        return new ResponseEntity<>(orderDTO, HttpStatus.ACCEPTED);
    }
}
