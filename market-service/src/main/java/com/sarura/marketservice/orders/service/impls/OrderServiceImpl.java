package com.sarura.marketservice.orders.service.impls;

import com.sarura.marketservice.client.UserClient;
import com.sarura.marketservice.entities.Product;
import com.sarura.marketservice.exceptions.BadRequestException;
import com.sarura.marketservice.exceptions.ForbiddenException;
import com.sarura.marketservice.orders.entities.Order;
import com.sarura.marketservice.orders.enums.EOrderStatus;
import com.sarura.marketservice.orders.repositories.IOrderRepository;
import com.sarura.marketservice.orders.requests.CreateOrderRequest;
import com.sarura.marketservice.orders.requests.UpdateOrderStatusRequest;
import com.sarura.marketservice.orders.service.IOrderService;
import com.sarura.marketservice.repositories.IProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements IOrderService {

    private final IOrderRepository orderRepository;

    // Read-only use of Product's own repository to look a product up by id -
    // never written to from here. See the class-level note on
    // createOrder(...) for why stock is validated but NOT decremented here.
    private final IProductRepository productRepository;

    private final UserClient userClient;

    // Status transitions allowed by updateOrderStatus(...). Deliberately
    // forward-only: PENDING -> CONFIRMED/CANCELLED, CONFIRMED ->
    // FULFILLED/CANCELLED, FULFILLED/CANCELLED are terminal (no jumping
    // back from FULFILLED to PENDING, etc).
    private static final Map<EOrderStatus, Set<EOrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            EOrderStatus.PENDING, EnumSet.of(EOrderStatus.CONFIRMED, EOrderStatus.CANCELLED),
            EOrderStatus.CONFIRMED, EnumSet.of(EOrderStatus.FULFILLED, EOrderStatus.CANCELLED),
            EOrderStatus.FULFILLED, EnumSet.noneOf(EOrderStatus.class),
            EOrderStatus.CANCELLED, EnumSet.noneOf(EOrderStatus.class)
    );

    // Stock-decrement timing decision: this deliberately does NOT decrement
    // Product.quantity anywhere in this class. The task that requested this
    // feature explicitly reserved "reserve stock on creation" as the more
    // defensible default for a real system, but also explicitly constrained
    // this build to only ever READ Product's repository, never write to it
    // (Product's own write path is owned by ProductServiceImpl, untouched
    // here). Given that constraint, the safe choice is validation-only: a
    // requested quantity that exceeds the product's CURRENT quantity at
    // order-creation time is rejected, but nothing is reserved/decremented.
    // Real, known consequence: two buyers can each successfully order the
    // last N units (a race), and an order's existence alone doesn't reduce
    // what GET /product shows as available. Fixing that for real requires a
    // decrement (or reservation) path added to Product's own write side -
    // out of scope for this change, flagged here for whoever owns that.
    @Override
    public Order createOrder(CreateOrderRequest createOrderRequest, String authToken) {
        String buyerEmail = userClient.getCurrentUserEmail(authToken);

        Product product = productRepository.findById(createOrderRequest.getProductId())
                .orElseThrow(() -> new BadRequestException("Product not found"));

        if (createOrderRequest.getQuantity() > product.getQuantity()) {
            throw new BadRequestException("Requested quantity exceeds available stock");
        }

        Order order = Order.builder()
                .productId(product.getId())
                .buyerEmail(buyerEmail)
                .farmerId(product.getOwnerId())
                .quantity(createOrderRequest.getQuantity())
                .unitPriceAtOrder(product.getUnitPrice())
                .status(EOrderStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        return orderRepository.save(order);
    }

    @Override
    public Page<Order> getMyOrders(Pageable pageable, String authToken) {
        String buyerEmail = userClient.getCurrentUserEmail(authToken);
        return orderRepository.findByBuyerEmail(buyerEmail, pageable);
    }

    @Override
    public Page<Order> getReceivedOrders(Pageable pageable, String authToken) {
        UUID currentUserId = userClient.getCurrentUserId(authToken);
        return orderRepository.findByFarmerId(currentUserId, pageable);
    }

    @Override
    public Order updateOrderStatus(UUID id, UpdateOrderStatusRequest updateOrderStatusRequest, String authToken) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Order not found"));

        UUID currentUserId = userClient.getCurrentUserId(authToken);

        // Authorization is checked against Order.farmerId (snapshotted at
        // creation time), not a fresh Product lookup - so this still works
        // correctly even if the underlying product is later deleted.
        if (!order.getFarmerId().equals(currentUserId)) {
            throw new ForbiddenException("You are not authorized to update this order");
        }

        EOrderStatus newStatus = updateOrderStatusRequest.getStatus();
        Set<EOrderStatus> allowedNext = ALLOWED_TRANSITIONS.getOrDefault(order.getStatus(), EnumSet.noneOf(EOrderStatus.class));

        if (!allowedNext.contains(newStatus)) {
            throw new BadRequestException(
                    "Cannot transition order from " + order.getStatus() + " to " + newStatus
            );
        }

        order.setStatus(newStatus);
        return orderRepository.save(order);
    }
}
