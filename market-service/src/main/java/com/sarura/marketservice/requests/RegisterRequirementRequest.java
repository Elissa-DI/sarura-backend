package com.sarura.marketservice.requests;

import lombok.Data;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
public class RegisterRequirementRequest {

    private String product;
    private Double amount;

}
