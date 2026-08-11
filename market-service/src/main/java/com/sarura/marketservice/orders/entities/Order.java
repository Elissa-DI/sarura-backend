package com.sarura.marketservice.orders.entities;

import com.sarura.marketservice.orders.enums.EOrderStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "market_orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID productId;

    // Resolved server-side from the caller's auth token at creation time -
    // never trust a client-supplied buyer identity.
    private String buyerEmail;

    // Copied from Product.ownerId at order-creation time so the order still
    // knows who to notify/authorize against even if the product is later
    // deleted or reassigned.
    private UUID farmerId;

    private Integer quantity;

    // Snapshot of Product.unitPrice at order-creation time - prices can
    // change later, the order should remember what it actually cost.
    private Double unitPriceAtOrder;

    @Enumerated(EnumType.STRING)
    private EOrderStatus status;

    private LocalDateTime createdAt;
}
