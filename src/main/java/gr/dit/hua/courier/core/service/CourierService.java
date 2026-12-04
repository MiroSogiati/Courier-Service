package gr.dit.hua.courier.core.service;

import gr.dit.hua.courier.core.dto.DeliveryRequest;
import gr.dit.hua.courier.core.dto.DeliveryResponse;
import gr.dit.hua.courier.core.model.DeliveryStatus;

/**
 * Defines delivery operations provided by the Courier Service.
 */
public interface CourierService {
    /** Creates a delivery or returns its existing idempotent result. */
    DeliveryResponse deliverOrder(DeliveryRequest request);

    /** Retrieves a delivery using its public tracking ID. */
    DeliveryResponse getDeliveryByTrackingId(String trackingId);

    /** Marks a delivery as delivered when its current state permits it. */
    DeliveryResponse markDelivered(String trackingId);

    /** Applies a valid status transition to a delivery. */
    DeliveryResponse updateStatus(String trackingId, DeliveryStatus targetStatus);
}
