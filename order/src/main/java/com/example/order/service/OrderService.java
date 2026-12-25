package com.example.order.service;

import com.example.order.dto.OrderDTO;
import com.example.order.dto.RequestedProductDTO;
import com.example.order.dto.StockReservationResultDTO;
import com.example.order.enums.OrderStatus;
import com.example.order.entity.Order;
import com.example.order.entity.OrderItem;
import com.example.order.event.InventoryReservationResultEvent;
import com.example.order.event.OrderCreatedEvent;
import com.example.order.event.OrderItemEvent;
import com.example.order.event.ReservedItemEvent;
import com.example.order.kafka.KafkaProducer;
import com.example.order.repository.OrderRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final KafkaProducer kafkaProducer;
    private final OrderRepo orderRepo;

    @Transactional
    public OrderDTO addOrder(OrderDTO orderDTO) {

        Order order = new Order();

        order.setUserId(orderDTO.getUserId());
        order.setStatus(OrderStatus.PENDING);

        List<OrderItem> items = orderDTO.getRequestedProducts()
                .stream()
                .map(itemDTO -> {
                    OrderItem item = new OrderItem();
                    item.setProductId(itemDTO.getProductId());
                    item.setRequestedQuantity(itemDTO.getQuantity());
                    item.setOrder(order);
                    return item;
                })
                .toList();

        order.setItems(items);

        Order savedOrder = orderRepo.save(order);

        List<OrderItemEvent> itemEvents = orderDTO.getRequestedProducts()
                .stream()
                .map(RequestedProductDTO::toEvent)
                .toList();

        OrderCreatedEvent event = new OrderCreatedEvent(
                savedOrder.getId(),
                savedOrder.getUserId(),
                itemEvents
        );



        orderDTO.setOrderId(savedOrder.getId());
        orderDTO.setOrderStatus(savedOrder.getStatus());
        kafkaProducer.sendOrderCreated(event);

        return orderDTO;
    }

    @Transactional
    public void saveOrder(InventoryReservationResultEvent event) {
        Order order = orderRepo.findById(event.getOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        order.setStatus(event.getStatus());

        Map<Long, ReservedItemEvent> results = event.getItems().stream()
                .collect(Collectors.toMap(ReservedItemEvent::getProductId, Function.identity()));

        order.getItems().forEach(item -> {
            ReservedItemEvent result = results.get(item.getProductId());
            if (result != null) {
                item.setAvailableQuantity(result.getAvailableQuantity());
                item.setSufficient(result.isSufficient());
            }
        });
    }

    @Transactional(readOnly = true)
    public OrderDTO getOrderById(Long id) {

        Order order = orderRepo.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        System.out.println(order.getId());

        List<RequestedProductDTO> requestedProducts = order.getItems()
                .stream()
                .map(item -> new RequestedProductDTO(
                        item.getProductId(),
                        item.getRequestedQuantity()
                ))
                .toList();

        List<StockReservationResultDTO> reservationResults = order.getItems()
                .stream()
                .map(item -> new StockReservationResultDTO(
                        item.getProductId(),
                        item.getRequestedQuantity(),
                        item.getAvailableQuantity(),
                        item.isSufficient()
                ))
                .toList();

        return new OrderDTO(
                order.getId(),
                order.getUserId(),
                requestedProducts,
                order.getStatus(),
                reservationResults
        );
    }
}