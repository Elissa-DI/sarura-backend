package com.sarura.marketservice.orders.controllers;

import com.sarura.marketservice.domains.ApiResponse;
import com.sarura.marketservice.orders.entities.Order;
import com.sarura.marketservice.orders.requests.CreateOrderRequest;
import com.sarura.marketservice.orders.requests.UpdateOrderStatusRequest;
import com.sarura.marketservice.orders.service.impls.OrderServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderServiceImpl orderService;

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Order>> createOrder(
            @RequestBody CreateOrderRequest createOrderRequest,
            @RequestHeader("Authorization") String authHeader
    ) {
        Order response = this.orderService.createOrder(createOrderRequest, authHeader);
        return new ApiResponse<>(HttpStatus.CREATED, "Order placed successfully", response).toResponseEntity();
    }

    // The caller's own orders as a buyer.
    @GetMapping(path = "/my-orders", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Page<Order>>> getMyOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestHeader("Authorization") String authHeader
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Order> response = this.orderService.getMyOrders(pageable, authHeader);
        return new ApiResponse<>(HttpStatus.OK, "Orders successfully retrieved", response).toResponseEntity();
    }

    // Orders placed against products the caller owns, as a farmer.
    @GetMapping(path = "/received", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Page<Order>>> getReceivedOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestHeader("Authorization") String authHeader
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Order> response = this.orderService.getReceivedOrders(pageable, authHeader);
        return new ApiResponse<>(HttpStatus.OK, "Orders successfully retrieved", response).toResponseEntity();
    }

    @PatchMapping(path = "/{id}/status", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Order>> updateOrderStatus(
            @PathVariable UUID id,
            @RequestBody UpdateOrderStatusRequest updateOrderStatusRequest,
            @RequestHeader("Authorization") String authHeader
    ) {
        Order response = this.orderService.updateOrderStatus(id, updateOrderStatusRequest, authHeader);
        return new ApiResponse<>(HttpStatus.OK, "Order status updated successfully", response).toResponseEntity();
    }
}
