package com.example.order.service;

import com.example.order.dto.OrderDTO;
import com.example.order.enums.OrderStatus;
import com.example.order.entity.Order;
import com.example.order.entity.OrderItem;
import com.example.order.event.OrderCreatedEvent;
import com.example.order.event.OrderItemEvent;
import com.example.order.kafka.KafkaProducer;
import com.example.order.repository.OrderRepo;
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
    public OrderDTO addOrder(OrderDTO orderDTO)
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
        List<OrderItemEvent> itemEventList = orderDTO.getRequestedProducts()
                .stream()
                .map(itemDTO -> {
                    OrderItemEvent itemEvent = new OrderItemEvent();
                    itemEvent.setProductId(itemDTO.getProductId());
                    itemEvent.setQuantity(itemDTO.getQuantity());
                    return itemEvent;
                })
                .toList();

        order.setItems(items);

        Order savedOrder = orderRepo.save(order);
        orderDTO.setOrderId(savedOrder.getId());
        orderDTO.setOrderStatus(savedOrder.getStatus());

        OrderCreatedEvent orderCreatedEvent=new OrderCreatedEvent(
                savedOrder.getId(),
                savedOrder.getUserId(),
                itemEventList
        );

        kafkaProducer.sendOrderCreated(orderCreatedEvent);
        return orderDTO;
    }

}
