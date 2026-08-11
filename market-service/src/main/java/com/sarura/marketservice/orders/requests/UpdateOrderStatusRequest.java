package com.sarura.marketservice.orders.requests;

import com.sarura.marketservice.orders.enums.EOrderStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
public class UpdateOrderStatusRequest {

    @NotNull
    private EOrderStatus status;
}
