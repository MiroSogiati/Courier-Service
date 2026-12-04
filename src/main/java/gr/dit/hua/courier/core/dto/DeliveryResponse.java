package gr.dit.hua.courier.core.dto;

import gr.dit.hua.courier.core.model.DeliveryStatus;

/**
 * Public delivery details returned by Courier API endpoints and callbacks.
 *
 * @param trackingId public tracking identifier assigned to the delivery
 * @param orderId associated Foodie order ID
 * @param status current delivery lifecycle state
 * @param estimatedMinutes estimated time to delivery, in minutes
 */
public record DeliveryResponse(
        String trackingId,
        Long orderId,
        DeliveryStatus status,
        int estimatedMinutes
) {}
