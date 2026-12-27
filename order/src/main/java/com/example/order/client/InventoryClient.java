package com.example.order.client;

import com.example.order.dto.ProductDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

@FeignClient(name = "inventory-service",url="http://localhost:8081/inventory")
public interface InventoryClient {

    @PostMapping("/getproducts")
    List<ProductDTO> getProducts(List<Long> productIds);
}
