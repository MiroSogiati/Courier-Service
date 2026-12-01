package gr.dit.hua.courier.core.service.impl;

import gr.dit.hua.courier.core.dto.DeliveryRequest;
import gr.dit.hua.courier.core.dto.DeliveryResponse;
import gr.dit.hua.courier.core.model.Delivery;
import gr.dit.hua.courier.core.model.DeliveryStatus;
import gr.dit.hua.courier.core.repository.DeliveryRepository;
import gr.dit.hua.courier.core.service.CourierService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Transactional
public class CourierServiceImpl implements CourierService {

    private static final Logger log = LoggerFactory.getLogger(CourierServiceImpl.class);

    private final DeliveryRepository deliveryRepository;
    private final RestClient restClient;

    public CourierServiceImpl(final DeliveryRepository deliveryRepository,
                              final RestClient.Builder restClientBuilder) {
        if (deliveryRepository == null) {
            throw new IllegalArgumentException("DeliveryRepository must not be null");
        }
        if (restClientBuilder == null) {
            throw new IllegalArgumentException("RestClient.Builder must not be null");
        }
        this.deliveryRepository = deliveryRepository;
        this.restClient = restClientBuilder.build();
    }

    @Override
    public DeliveryResponse deliverOrder(final DeliveryRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Delivery request must not be null");
        }

        if (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) {
            return deliveryRepository.findByIdempotencyKey(request.idempotencyKey().trim())
                    .map(this::toResponse)
                    .orElseGet(() -> createAndSaveDelivery(request));
        }

        return createAndSaveDelivery(request);
    }

    private DeliveryResponse createAndSaveDelivery(final DeliveryRequest request) {
        String idempotencyKey = (request.idempotencyKey() != null && !request.idempotencyKey().isBlank())
                ? request.idempotencyKey().trim()
                : UUID.randomUUID().toString();

        String trackingId = "TRK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        int estimatedMinutes = ThreadLocalRandom.current().nextInt(15, 31);

        Delivery delivery = new Delivery(
                idempotencyKey,
                trackingId,
                request.orderId(),
                request.pickupAddress(),
                request.deliveryAddress(),
                request.customerPhone(),
                request.callbackUrl(),
                DeliveryStatus.PENDING,
                estimatedMinutes
        );

        Delivery saved = deliveryRepository.save(delivery);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse getDeliveryByTrackingId(final String trackingId) {
        Delivery delivery = deliveryRepository.findByTrackingId(trackingId)
                .orElseThrow(() -> new NoSuchElementException("Delivery not found for trackingId: " + trackingId));
        return toResponse(delivery);
    }

    @Override
    public DeliveryResponse markDelivered(final String trackingId) {
        Delivery delivery = deliveryRepository.findByTrackingId(trackingId)
                .orElseThrow(() -> new NoSuchElementException("Delivery not found for trackingId: " + trackingId));

        delivery.setStatus(DeliveryStatus.DELIVERED);
        if (delivery.getDeliveredAt() == null) {
            delivery.setDeliveredAt(Instant.now());
        }

        Delivery updated = deliveryRepository.save(delivery);
        DeliveryResponse response = toResponse(updated);

        sendDeliveryCallback(updated, response);

        return response;
    }

    private void sendDeliveryCallback(final Delivery delivery, final DeliveryResponse response) {
        String callbackUrl = delivery.getCallbackUrl();
        if (callbackUrl == null || callbackUrl.isBlank()) {
            return;
        }

        try {
            restClient.post()
                    .uri(callbackUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(response)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Successfully sent delivery callback for trackingId={} to {}", delivery.getTrackingId(), callbackUrl);
        } catch (Exception ex) {
            log.warn("Failed to send delivery callback for trackingId={} to {}: {}",
                    delivery.getTrackingId(), callbackUrl, ex.getMessage());
        }
    }

    private DeliveryResponse toResponse(final Delivery delivery) {
        return new DeliveryResponse(
                delivery.getTrackingId(),
                delivery.getOrderId(),
                delivery.getStatus(),
                delivery.getEstimatedMinutes()
        );
    }
}