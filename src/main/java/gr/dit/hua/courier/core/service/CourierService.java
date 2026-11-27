package gr.dit.hua.courier.core.service;

import gr.dit.hua.courier.core.dto.DeliveryRequest;
import gr.dit.hua.courier.core.dto.DeliveryResponse;

public interface CourierService {
    DeliveryResponse deliverOrder(DeliveryRequest request);
    DeliveryResponse getDeliveryByTrackingId(String trackingId);
    DeliveryResponse markDelivered(String trackingId);
}