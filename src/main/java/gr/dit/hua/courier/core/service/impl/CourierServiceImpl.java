package gr.dit.hua.courier.core.service.impl;

import gr.dit.hua.courier.core.dto.DeliveryRequest;
import gr.dit.hua.courier.core.dto.DeliveryResponse;
import gr.dit.hua.courier.core.service.CourierService;
import org.springframework.stereotype.Service;

@Service
public class CourierServiceImpl implements CourierService {
    //TODO COURIER SERVICES
    @Override
    public DeliveryResponse deliverOrder(DeliveryRequest request) {
        return null;
    }

    @Override
    public DeliveryResponse getDeliveryByTrackingId(String trackingId) {
        return null;
    }

    @Override
    public DeliveryResponse markDelivered(String trackingId) {
        return null;
    }
}
