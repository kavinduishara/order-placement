package com.example.order.controller;

import com.example.order.dto.OrderDTO;
import com.example.order.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin
@RestController
@RequestMapping("/order")
public class OrderController {

    private final OrderService orderService;

    OrderController(OrderService orderService){
        this.orderService=orderService;
    }

    @PostMapping("/place-order")
    public ResponseEntity<OrderDTO> addOrder(@RequestBody OrderDTO orderDTO)
    {
        return new ResponseEntity<>(orderService.addOrder(orderDTO), HttpStatus.ACCEPTED);
    }

    @GetMapping("/get/{id}")
    public OrderDTO getOrder(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health()
    {
        return new ResponseEntity<String>("server is healthy", HttpStatus.OK);
    }
}
