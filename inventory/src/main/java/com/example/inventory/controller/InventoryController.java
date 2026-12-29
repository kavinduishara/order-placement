
package com.example.inventory.controller;

import com.example.inventory.dto.ProductDTO;
import com.example.inventory.dto.ProductPatchDTO;
import com.example.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin
@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryService inventoryService;
    public InventoryController(InventoryService inventoryService){
        this.inventoryService = inventoryService;
    }

    @GetMapping("/getallproducts")
    public List<ProductDTO> getAllProducts() {
        return inventoryService.getAllProducts();
    }

    @PostMapping("/addproducts")
    public List<ProductDTO> addProducts(@Valid @RequestBody List<ProductDTO> productDTOs) {
        return inventoryService.addProducts(productDTOs);
    }

    @PatchMapping("/patchproducts")
    public List<ProductDTO> patchProducts(@Valid @RequestBody List<ProductPatchDTO> products) {
        return inventoryService.patchProducts(products);
    }

    @PostMapping("/getproducts")
    public List<ProductDTO> getProducts(@Valid @RequestBody List<Long> productIds) {
        return inventoryService.getProducts(productIds);
    }

    @PostMapping("/cancel/{id}")
    public String cancelOrder(@PathVariable Long id) {
        return inventoryService.cancelReservation(id);
    }


}
