package gr.dit.hua.courier.core.dto;

import gr.dit.hua.courier.core.model.DeliveryStatus;

public record DeliveryResponse(
        String trackingId,
        Long orderId,
        DeliveryStatus status,
        int estimatedMinutes
) {}