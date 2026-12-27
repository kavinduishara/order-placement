package com.example.order.dto;

import com.example.order.event.OrderItemEvent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RequestedProductDTO {

    @NotNull
    @Positive
    private Long productId;

    @NotNull
    @Positive
    private Integer quantity;

    private ProductDTO productDTO;

    public OrderItemEvent toEvent(){
        return new OrderItemEvent(productId,quantity);
    }
}