package com.sarura.marketservice.entities;

import com.sarura.marketservice.enums.ECategory;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "market_products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String name;
    private Double unitPrice;
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    private ECategory category;

    private byte[] image;

    private UUID ownerId;


}
