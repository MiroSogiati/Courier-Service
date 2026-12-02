package gr.dit.hua.courier.core.service;

import gr.dit.hua.courier.core.dto.DeliveryRequest;
import gr.dit.hua.courier.core.dto.DeliveryResponse;
import gr.dit.hua.courier.core.model.DeliveryStatus;

public interface CourierService {
    DeliveryResponse deliverOrder(DeliveryRequest request);
    DeliveryResponse getDeliveryByTrackingId(String trackingId);
    DeliveryResponse markDelivered(String trackingId);
    DeliveryResponse updateStatus(String trackingId, DeliveryStatus targetStatus);
}