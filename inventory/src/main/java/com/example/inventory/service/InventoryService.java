package com.example.inventory.service;

import com.example.inventory.dto.*;
import com.example.inventory.entity.InventoryReservation;
import com.example.inventory.entity.Product;
import com.example.inventory.entity.ReservationItem;
import com.example.inventory.enums.OrderStatus;
import com.example.inventory.event.InventoryReservationResultEvent;
import com.example.inventory.event.OrderCreatedEvent;
import com.example.inventory.event.OrderItemEvent;
import com.example.inventory.event.ReservedItemEvent;
import com.example.inventory.kafka.KafkaProducer;
import com.example.inventory.repository.InventoryReservationRepo;
import com.example.inventory.repository.ProductsRepo;
import com.example.inventory.repository.ReservationItemRepo;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

@Service
public class InventoryService {

    private final ProductsRepo productsRepo;
    private final ReservationItemRepo reservationItemRepo;
    private final InventoryReservationRepo inventoryReservationRepo;
    private final KafkaProducer kafkaProducer;

    public InventoryService(
            ProductsRepo productsRepo,
            ReservationItemRepo reservationItemRepo,
            InventoryReservationRepo inventoryReservationRepo,
            KafkaProducer kafkaProducer) {
        this.productsRepo = productsRepo;
        this.reservationItemRepo = reservationItemRepo;
        this.inventoryReservationRepo = inventoryReservationRepo;
        this.kafkaProducer = kafkaProducer;
    }

    // Add products
    @Transactional
    public List<ProductDTO> addProducts(List<ProductDTO> productDTOs) {
        List<Product> products = productDTOs.stream()
                .map(ProductDTO::toEntity)
                .toList();

        return productsRepo.saveAll(products)
                .stream()
                .map(Product::toDTO)
                .toList();
    }

    @Transactional
    public List<ProductDTO> patchProducts(List<ProductPatchDTO> products) {
        List<Product> updatedProducts = new ArrayList<>();

        for (ProductPatchDTO dto : products) {
            Product product = productsRepo.findById(dto.getId())
                    .orElseThrow(() ->
                            new EntityNotFoundException("Product not found: " + dto.getId())
                    );

            if (dto.getName() != null && !dto.getName().isBlank()) {
                product.setName(dto.getName());
            }

            if (dto.getUnitPrice() != null) {
                product.setUnitPrice(dto.getUnitPrice());
            }

            if (dto.getAddingQuantity() != null) {
                product.setAvailableQuantity(
                        product.getAvailableQuantity() + dto.getAddingQuantity()
                );
            }

            updatedProducts.add(product);
        }

        return updatedProducts.stream()
                .map(Product::toDTO)
                .toList();
    }


    // Get all products
    @Transactional(readOnly = true)
    public List<ProductDTO> getAllProducts() {
        return productsRepo.findAll()
                .stream()
                .map(Product::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> getProducts(List<Long> productIds) {
        return productsRepo.findAllById(productIds)
                .stream()
                .map(Product::toDTO)
                .toList();
    }

    // Reserve stock for an order (all or nothing, safe to call twice)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InventoryReservationResultEvent reserveProducts(OrderCreatedEvent event) {

        Long orderId = event.getOrderId();
        if (orderId == null) {
            throw new IllegalArgumentException("Order ID is required");
        }

        Map<Long, Integer> quantities = aggregateQuantities(event.getItems());

        Optional<InventoryReservation> existing =
                inventoryReservationRepo.findByOrderId(orderId);
        if (existing.isPresent()) {
            return handleExistingReservation(existing.get());
        }

        // Lock products in ascending ID order (TreeMap) to avoid deadlocks.
        Map<Long, Product> products = new LinkedHashMap<>();
        for (Long productId : quantities.keySet()) {
            productsRepo.findByIdForUpdate(productId)
                    .ifPresent(product -> products.put(productId, product));
        }

        // Another transaction may have handled this order while we waited.
        existing = inventoryReservationRepo.findByOrderId(orderId);
        if (existing.isPresent()) {
            return handleExistingReservation(existing.get());
        }

        // Check every item before changing any stock.
        List<ReservedItemEvent> results = new ArrayList<>();
        boolean sufficient = true;

        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            int stock = stockOf(product);
            boolean available = product != null && stock >= entry.getValue();

            String message = product == null ? "Product not found"
                    : available ? "Stock available"
                    : "Insufficient stock";

            results.add(new ReservedItemEvent(
                    entry.getKey(), entry.getValue(), stock, available, message));

            sufficient &= available;
        }

        OrderStatus status = sufficient
                ? OrderStatus.RESERVED
                : OrderStatus.NOT_SUFFICIENT;

        // Record the outcome, including rejections, so a redelivered event
        // gets the same answer. Requires UNIQUE(order_id).
        InventoryReservation reservation = inventoryReservationRepo.saveAndFlush(
                InventoryReservation.builder()
                        .orderId(orderId)
                        .status(status)
                        .build());

        reservationItemRepo.saveAll(quantities.entrySet().stream()
                .map(entry -> ReservationItem.builder()
                        .reservation(reservation)
                        .productId(entry.getKey())
                        .quantity(entry.getValue())
                        .build())
                .toList());

        if (sufficient) {
            // Managed entities are flushed automatically at commit.
            quantities.forEach((productId, quantity) -> {
                Product product = products.get(productId);
                product.setAvailableQuantity(product.getAvailableQuantity() - quantity);
            });
        }

        InventoryReservationResultEvent result = buildResult(orderId, status, results);
        publishAfterCommit(result);
        return result;
    }

    // Cancel a reservation and restore its stock
    @Transactional
    public String cancelReservation(Long orderId) {

        InventoryReservation reservation =
                inventoryReservationRepo.findByOrderIdForUpdate(orderId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Reservation not found for order: " + orderId));

        if (reservation.getStatus() == OrderStatus.RELEASED) {
            return "Reservation already cancelled";
        }

        if (reservation.getStatus() == OrderStatus.NOT_SUFFICIENT) {
            return "No stock was reserved for this order";
        }

        if (reservation.getStatus() != OrderStatus.RESERVED) {
            throw new IllegalStateException(
                    "Cannot cancel reservation with status: " + reservation.getStatus());
        }

        Map<Long, Integer> quantitiesToRestore = new TreeMap<>();
        for (ReservationItem item :
                reservationItemRepo.findByReservation_Id(reservation.getId())) {
            quantitiesToRestore.merge(
                    item.getProductId(), item.getQuantity(), Math::addExact);
        }

        // TreeMap iteration keeps the same lock order as reserveProducts.
        quantitiesToRestore.forEach((productId, quantity) -> {
            Product product = productsRepo.findByIdForUpdate(productId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Product not found: " + productId));

            product.setAvailableQuantity(Math.addExact(stockOf(product), quantity));
        });

        reservation.setStatus(OrderStatus.RELEASED);
        return "Reservation cancelled successfully";
    }

    // Merge duplicate product IDs and validate the request.
    private Map<Long, Integer> aggregateQuantities(List<OrderItemEvent> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("At least one product is required");
        }

        Map<Long, Integer> quantities = new TreeMap<>();
        for (OrderItemEvent item : items) {
            if (item == null
                    || item.getProductId() == null || item.getProductId() <= 0
                    || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new IllegalArgumentException(
                        "Valid product IDs and positive quantities are required");
            }
            quantities.merge(item.getProductId(), item.getQuantity(), Math::addExact);
        }
        return quantities;
    }

    // Duplicate order event: repeat the original outcome, never touch stock.
    private InventoryReservationResultEvent handleExistingReservation(
            InventoryReservation reservation) {

        OrderStatus status = reservation.getStatus();
        boolean reserved = status == OrderStatus.RESERVED;

        List<ReservedItemEvent> items = reservationItemRepo
                .findByReservation_Id(reservation.getId())
                .stream()
                .map(item -> new ReservedItemEvent(
                        item.getProductId(),
                        item.getQuantity(),
                        stockOf(productsRepo.findById(item.getProductId()).orElse(null)),
                        reserved,
                        "Order already processed with status: " + status))
                .toList();

        InventoryReservationResultEvent result =
                buildResult(reservation.getOrderId(), status, items);

        // A released order is a stale duplicate, so nothing is published.
        if (reserved || status == OrderStatus.NOT_SUFFICIENT) {
            publishAfterCommit(result);
        }
        return result;
    }

    private InventoryReservationResultEvent buildResult(
            Long orderId, OrderStatus status, List<ReservedItemEvent> items) {
        InventoryReservationResultEvent result = new InventoryReservationResultEvent();
        result.setOrderId(orderId);
        result.setStatus(status);
        result.setItems(items);
        return result;
    }

    // Publish only once the database changes are really committed.
    private void publishAfterCommit(InventoryReservationResultEvent result) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        kafkaProducer.sendInventoryReserved(result);
                    }
                });
    }

    private static int stockOf(Product product) {
        return product == null || product.getAvailableQuantity() == null
                ? 0
                : product.getAvailableQuantity();
    }
}