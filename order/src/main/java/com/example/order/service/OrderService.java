package com.example.order.service;

import com.example.order.client.InventoryClient;
import com.example.order.dto.*;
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
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final KafkaProducer kafkaProducer;
    private final OrderRepo orderRepo;
    private final InventoryClient inventoryClient;

    @Transactional
    public CreateOrderRequest addOrder(CreateOrderRequest createOrderRequest) {

        Order order = new Order();

        order.setUserId(createOrderRequest.getUserId());
        order.setStatus(OrderStatus.PENDING);

        List<OrderItem> items = createOrderRequest.getRequestedProducts()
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

        List<OrderItemEvent> itemEvents = createOrderRequest.getRequestedProducts()
                .stream()
                .map(RequestedProductDTO::toEvent)
                .toList();

        OrderCreatedEvent event = new OrderCreatedEvent(
                savedOrder.getId(),
                savedOrder.getUserId(),
                itemEvents
        );



        createOrderRequest.setOrderId(savedOrder.getId());
        createOrderRequest.setOrderStatus(savedOrder.getStatus());
        kafkaProducer.sendOrderCreated(event);

        return createOrderRequest;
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
    public OrderResponseDTO getOrderById(Long id) {

        Order order = orderRepo.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        List<Long> productIds = order.getItems()
                .stream()
                .map(OrderItem::getProductId)
                .distinct()
                .toList();

        List<ProductDTO> products = productIds.isEmpty()
                ? List.of()
                : inventoryClient.getProducts(productIds);

        Map<Long, ProductDTO> productDTOMap = products.stream()
                .collect(Collectors.toMap(
                        ProductDTO::getId,
                        Function.identity()
                ));

        List<OrderItemResponseDTO> items = order.getItems()
                .stream()
                .map(item -> {
                    ProductDTO product = productDTOMap.get(item.getProductId());

                    return new OrderItemResponseDTO(
                            item.getProductId(),
                            product != null ? product.getName() : null,
                            product != null ? product.getUnitPrice() : null,
                            item.getRequestedQuantity(),
                            item.getAvailableQuantity(),
                            item.isSufficient()
                    );
                })
                .toList();

        return new OrderResponseDTO(
                order.getId(),
                order.getUserId(),
                order.getStatus(),
                items
        );
    }
}