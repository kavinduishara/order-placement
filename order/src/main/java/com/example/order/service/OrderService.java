package com.example.order.service;

import com.example.order.dto.OrderDTO;
import com.example.order.dto.OrderStatus;
import com.example.order.entity.Order;
import com.example.order.entity.OrderItem;
import com.example.order.kafka.KafkaProducer;
import com.example.order.repository.OrderItemRepo;
import com.example.order.repository.OrderRepo;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderService {

    private final KafkaProducer kafkaProducer;
    private final OrderRepo orderRepo;

    OrderService(KafkaProducer kafkaProducer, OrderRepo orderRepo){
        this.kafkaProducer=kafkaProducer;
        this.orderRepo = orderRepo;
    }
    public void addOrder(OrderDTO orderDTO)
    {
        Order order = new Order();

        order.setUserId(orderDTO.getUserId());
        order.setStatus(OrderStatus.PENDING);

        List<OrderItem> items = orderDTO.getRequestedProducts()
                .stream()
                .map(itemDTO -> {
                    OrderItem item = new OrderItem();
                    item.setProductId(itemDTO.getProductId());
                    item.setQuantity(itemDTO.getQuantity());
                    item.setOrder(order);
                    return item;
                })
                .toList();

        order.setItems(items);

        Order savedOrder = orderRepo.save(order);
        orderDTO.setOrderId(savedOrder.getId());

        kafkaProducer.sendOrderCreated(orderDTO);
    }

}
