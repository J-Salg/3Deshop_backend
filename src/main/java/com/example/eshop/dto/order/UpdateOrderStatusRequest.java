package com.example.eshop.dto.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateOrderStatusRequest {

    @NotBlank(message = "Status is required")
    @Pattern(   regexp = "PENDING|PROCESSING|SHIPPED|DELIVERED|CANCELLED",
                message = "Invalid order status")
    private String status;

}
