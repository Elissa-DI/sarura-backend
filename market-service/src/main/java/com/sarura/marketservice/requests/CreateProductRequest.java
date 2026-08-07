package com.sarura.marketservice.requests;


import com.sarura.marketservice.enums.ECategory;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

@Data
@Validated
public class CreateProductRequest {

    @NotNull
    private String name;
    @NotNull
    private Double unitPrice;
    @NotNull
    private Integer quantity;

    @NotNull
    private ECategory category;


    private MultipartFile image;
}
