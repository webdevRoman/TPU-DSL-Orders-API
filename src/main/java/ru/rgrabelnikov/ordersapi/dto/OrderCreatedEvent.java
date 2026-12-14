package ru.rgrabelnikov.ordersapi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record OrderCreatedEvent(
        @JsonProperty("order_id") UUID orderId,
        @JsonProperty("request_id") String requestId
) {
}
