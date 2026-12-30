package com.example.inventory.service;

import com.example.inventory.entity.InventoryReservation;
import com.example.inventory.entity.Product;
import com.example.inventory.event.InventoryReservationResultEvent;
import com.example.inventory.event.OrderCreatedEvent;
import com.example.inventory.event.OrderItemEvent;
import com.example.inventory.enums.OrderStatus;
import com.example.inventory.kafka.KafkaProducer;
import com.example.inventory.repository.InventoryReservationRepo;
import com.example.inventory.repository.ProductsRepo;
import com.example.inventory.repository.ReservationItemRepo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServicePositiveReservationTest {

    @Mock
    private ProductsRepo productsRepo;

    @Mock
    private ReservationItemRepo reservationItemRepo;

    @Mock
    private InventoryReservationRepo inventoryReservationRepo;

    @Mock
    private KafkaProducer kafkaProducer;

    @InjectMocks
    private InventoryService inventoryService;

    @BeforeEach
    void setUpTxSync() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDownTxSync() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void reserveProducts_sufficientStock_reservesDeductsLocksInOrderAndPublishesAfterCommit() {
        Long orderId = 101L;

        // Out-of-order + duplicate item to verify TreeMap locking (1L then 2L) and aggregation (total 4 for 2L)
        OrderItemEvent item2a = new OrderItemEvent();
        item2a.setProductId(2L);
        item2a.setQuantity(3);

        OrderItemEvent item1 = new OrderItemEvent();
        item1.setProductId(1L);
        item1.setQuantity(2);

        OrderItemEvent item2b = new OrderItemEvent();
        item2b.setProductId(2L);
        item2b.setQuantity(1);

        OrderCreatedEvent event = new OrderCreatedEvent();
        event.setOrderId(orderId);
        event.setItems(List.of(item2a, item1, item2b));

        Product p1 = new Product();
        p1.setId(1L);
        p1.setAvailableQuantity(5);

        Product p2 = new Product();
        p2.setId(2L);
        p2.setAvailableQuantity(10);

        when(inventoryReservationRepo.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(productsRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(p1));
        when(productsRepo.findByIdForUpdate(2L)).thenReturn(Optional.of(p2));
        when(inventoryReservationRepo.saveAndFlush(any(InventoryReservation.class)))
                .thenAnswer(invocation -> {
                    InventoryReservation r = invocation.getArgument(0);
                    r.setId(500L);
                    return r;
                });

        InventoryReservationResultEvent result = inventoryService.reserveProducts(event);

        assertThat(result.getOrderId()).isEqualTo(orderId);
        assertThat(result.getStatus()).isEqualTo(OrderStatus.RESERVED);
        assertThat(p1.getAvailableQuantity()).isEqualTo(3);
        assertThat(p2.getAvailableQuantity()).isEqualTo(6);

        var lockOrder = inOrder(productsRepo);
        lockOrder.verify(productsRepo).findByIdForUpdate(1L);
        lockOrder.verify(productsRepo).findByIdForUpdate(2L);

        verify(reservationItemRepo).saveAll(any());

        // Nothing is published until afterCommit runs
        verify(kafkaProducer, never()).sendInventoryReserved(any());
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);

        ArgumentCaptor<InventoryReservationResultEvent> captor =
                ArgumentCaptor.forClass(InventoryReservationResultEvent.class);
        verify(kafkaProducer).sendInventoryReserved(captor.capture());
        assertThat(captor.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(captor.getValue().getStatus()).isEqualTo(OrderStatus.RESERVED);
    }
}