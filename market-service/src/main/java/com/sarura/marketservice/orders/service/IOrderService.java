package com.sarura.marketservice.orders.service;

import com.sarura.marketservice.orders.entities.Order;
import com.sarura.marketservice.orders.requests.CreateOrderRequest;
import com.sarura.marketservice.orders.requests.UpdateOrderStatusRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface IOrderService {

    Order createOrder(CreateOrderRequest createOrderRequest, String authToken);
    Page<Order> getMyOrders(Pageable pageable, String authToken);
    Page<Order> getReceivedOrders(Pageable pageable, String authToken);
    Order updateOrderStatus(UUID id, UpdateOrderStatusRequest updateOrderStatusRequest, String authToken);
}
