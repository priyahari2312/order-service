package com.priya.orderservice.web.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderPlacedEvent(
        UUID orderId,
        String customerId,
        Instant placedAt,
        List<Item> items
) {
    public record Item(String sku, int quantity) {}
}