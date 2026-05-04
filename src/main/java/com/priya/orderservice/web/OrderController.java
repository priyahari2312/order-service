package com.priya.orderservice.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.priya.orderservice.domain.Order;
import com.priya.orderservice.domain.OutboxEvent;
import com.priya.orderservice.repository.OrderRepository;
import com.priya.orderservice.repository.OutboxEventRepository;
import com.priya.orderservice.web.dto.CreateOrderRequest;
import com.priya.orderservice.web.dto.OrderPlacedEvent;
import com.priya.orderservice.web.dto.OrderResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public OrderController(OrderRepository orderRepository,
                           OutboxEventRepository outboxRepository,
                           ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request)
            throws JsonProcessingException {

        Order order = new Order(request.customerId());
        request.items().forEach(i -> order.addItem(i.sku(), i.quantity()));
        Order saved = orderRepository.save(order);

        // Build the event payload
        var eventItems = saved.getItems().stream()
                .map(i -> new OrderPlacedEvent.Item(i.getSku(), i.getQuantity()))
                .toList();
        var event = new OrderPlacedEvent(
                saved.getId(), saved.getCustomerId(), saved.getCreatedAt(), eventItems);

        // Insert the outbox row — SAME transaction as the order
        String payloadJson = objectMapper.writeValueAsString(event);
        outboxRepository.save(new OutboxEvent(
                "Order", saved.getId().toString(), "OrderPlaced", payloadJson));

        return ResponseEntity
                .created(URI.create("/orders/" + saved.getId()))
                .body(OrderResponse.from(saved));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable UUID id) {
        /*return orderRepository.findById(id)
                .map(OrderResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());*/
        return  orderRepository.findById(id)
                .map(OrderResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}