package com.priya.orderservice.web.dto;

import com.priya.orderservice.domain.Order;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String customerId,
        String status,
        Instant createdAt,
        List<Item> items
) {
    public record Item(String sku, int quantity) {}

    public static OrderResponse from(Order order) {
        List<Item> items = order.getItems().stream().map(i -> new Item(i.getSku(),i.getQuantity())).toList();
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getStatus().name(),
                order.getCreatedAt(),
                items
        );
    }
}