package gr.dit.hua.courier.core.service.impl;

import gr.dit.hua.courier.core.dto.DeliveryRequest;
import gr.dit.hua.courier.core.dto.DeliveryResponse;
import gr.dit.hua.courier.core.model.Delivery;
import gr.dit.hua.courier.core.model.DeliveryStatus;
import gr.dit.hua.courier.core.repository.DeliveryRepository;
import gr.dit.hua.courier.core.service.CourierService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Implements delivery creation, lookup, status changes, and callback handling.
 * Database operations run inside Spring-managed transactions.
 */
@Service
@Transactional
public class CourierServiceImpl implements CourierService {

    private static final Logger log = LoggerFactory.getLogger(CourierServiceImpl.class);
    private final DeliveryRepository deliveryRepository;
    private final RestClient restClient;
    private final String callbackToken ;

    /**
     * Creates the service with its repository and configured HTTP client.
     *
     * @param deliveryRepository repository used to persist and find deliveries
     * @param restClientBuilder builder configured with callback timeouts
     * @throws IllegalArgumentException if a required dependency is null
     */
    public CourierServiceImpl(
            final DeliveryRepository deliveryRepository,
            final RestClient.Builder restClientBuilder,
            @Value("${courier.callback-token}") final String callbackToken) {

        if (deliveryRepository == null) throw new IllegalArgumentException("DeliveryRepository must not be null");
        if (restClientBuilder == null) throw new IllegalArgumentException("RestClient.Builder must not be null");
        if (callbackToken == null || callbackToken.isBlank()){
            throw new IllegalArgumentException("Courier Callback Token must not be blank.");
        }

        this.deliveryRepository = deliveryRepository;
        this.restClient = restClientBuilder.build();
        this.callbackToken = callbackToken ;

    }

    /**
     * Creates a delivery or returns the existing one when an identical
     * request with the same idempotency key is repeated.
     *
     * @param request validated delivery details
     * @return the new or previously created delivery
     * @throws IllegalArgumentException if the request is null
     * @throws ResponseStatusException with HTTP 409 if the key was used
     * with different request data
     */
    @Override
    public DeliveryResponse deliverOrder(final DeliveryRequest request) {
        if (request == null) throw new IllegalArgumentException("Delivery request must not be null");


        if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) return createAndSaveDelivery(request);


        String key = request.idempotencyKey().trim();
        Optional<Delivery> existing = deliveryRepository.findByIdempotencyKey(key);

        if (existing.isPresent()) {
            Delivery delivery = existing.get();

            boolean sameRequest =
                    Objects.equals(delivery.getOrderId(), request.orderId())
                            && Objects.equals(delivery.getPickupAddress(), request.pickupAddress())
                            && Objects.equals(delivery.getDeliveryAddress(), request.deliveryAddress())
                            && Objects.equals(delivery.getCustomerPhone(), request.customerPhone())
                            && Objects.equals(delivery.getCallbackUrl(), request.callbackUrl());

            if (!sameRequest) throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was already used with different request data");
            return toResponse(delivery);
        }

        return createAndSaveDelivery(request);
    }

    /**
     * Generates tracking details, initializes the delivery as PENDING,
     * and saves it to the database.
     *
     * @param request delivery details to persist
     * @return response representation of the saved delivery
     */
    private DeliveryResponse createAndSaveDelivery(final DeliveryRequest request) {
        String idempotencyKey = (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) ? request.idempotencyKey().trim() : UUID.randomUUID().toString();

        // The UUID is shortened to create a compact public tracking reference.
        String trackingId = "TRK-"
                + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();

        // nextInt's upper bound is exclusive, so estimates range from 20 to 59.
        int estimatedMinutes = ThreadLocalRandom.current().nextInt(20, 60);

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

        return toResponse(deliveryRepository.save(delivery));
    }

    /**
     * Finds a delivery by its tracking ID.
     *
     * @param trackingId public tracking ID to search for
     * @return the matching delivery
     * @throws ResponseStatusException with HTTP 404 if no delivery exists
     */
    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse getDeliveryByTrackingId(final String trackingId) {
        Delivery delivery = deliveryRepository
                .findByTrackingId(trackingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Delivery not found"));

        return toResponse(delivery);
    }

    /**
     * Requests the DELIVERED transition for a delivery.
     *
     * @param trackingId public tracking ID of the delivery to complete
     * @return the updated delivery
     * @throws ResponseStatusException with HTTP 404 if the delivery is missing,
     * or HTTP 409 if the current status cannot transition to DELIVERED
     */
    @Override
    public DeliveryResponse markDelivered(final String trackingId) {
        return updateStatus(trackingId, DeliveryStatus.DELIVERED);
    }

    /**
     * Applies a permitted status transition, records the delivery time when
     * the target is DELIVERED, and sends the completion callback.
     *
     * @param trackingId public tracking ID of the delivery to update
     * @param targetStatus requested next status
     * @return the updated delivery
     * @throws ResponseStatusException with HTTP 404 if the delivery is missing,
     * or HTTP 409 if the transition is not permitted
     */
    @Override
    public DeliveryResponse updateStatus(final String trackingId, final DeliveryStatus targetStatus) {

        Delivery delivery = deliveryRepository
                .findByTrackingId(trackingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Delivery not found"));

        DeliveryStatus currentStatus = delivery.getStatus();

        if (!currentStatus.canTransitionTo(targetStatus)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid delivery status transition: " + currentStatus + " -> " + targetStatus);
        delivery.setStatus(targetStatus);
        if (targetStatus == DeliveryStatus.DELIVERED) delivery.setDeliveredAt(Instant.now());

        Delivery updated = deliveryRepository.save(delivery);
        DeliveryResponse response = toResponse(updated);

        if (targetStatus == DeliveryStatus.DELIVERED) sendDeliveryCallback(updated, response);
        return response;
    }

    /**
     * Sends the delivery result to the callback URL. The call is synchronous;
     * failures are logged and do not roll back the delivery status. No retry
     * is performed here.
     *
     * @param delivery completed delivery whose callback URL will be used
     * @param response delivery data sent as the callback request body
     */
    private void sendDeliveryCallback(final Delivery delivery, final DeliveryResponse response) {

        String callbackUrl = delivery.getCallbackUrl();
        if (callbackUrl == null || callbackUrl.isBlank()) return;


        try {
            restClient.post()
                    .uri(callbackUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Courier-Callback-Token", callbackToken)
                    .body(response) ;
            log.info(
                    "Successfully sent delivery callback for trackingId={} to {}",
                    delivery.getTrackingId(),
                    callbackUrl);
        } catch (Exception ex) {
            log.warn(
                    "Failed to send delivery callback for trackingId={} to {}: {}",
                    delivery.getTrackingId(),
                    callbackUrl,
                    ex.getMessage());
        }
    }

    /**
     * Maps a persisted delivery entity to the response DTO exposed by the API.
     *
     * @param delivery delivery entity to map
     * @return API response containing the public delivery fields
     */
    private DeliveryResponse toResponse(final Delivery delivery) {
        return new DeliveryResponse(
                delivery.getTrackingId(),
                delivery.getOrderId(),
                delivery.getStatus(),
                delivery.getEstimatedMinutes()
        );
    }
}