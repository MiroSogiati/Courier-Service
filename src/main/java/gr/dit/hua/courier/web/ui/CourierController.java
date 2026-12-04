package gr.dit.hua.courier.web.ui;

import gr.dit.hua.courier.core.dto.DeliveryRequest;
import gr.dit.hua.courier.core.dto.DeliveryResponse;
import gr.dit.hua.courier.core.model.DeliveryStatus;
import gr.dit.hua.courier.core.service.CourierService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller exposing endpoints for creating, retrieving,
 * and updating courier deliveries.
 */
@RestController
@RequestMapping("/api/v1/deliveries")
public class CourierController {

    private final CourierService courierService;

    /**
     * Creates the REST controller with its delivery service.
     *
     * @param courierService service that handles delivery operations
     */
    public CourierController(final CourierService courierService) {this.courierService = courierService;}

    /**
     * Validates the request and creates a delivery.
     *
     * @param request delivery details supplied by the caller
     * @return the created delivery with HTTP 201 Created
     */
    @PostMapping
    public ResponseEntity<DeliveryResponse> createDelivery(@Valid @RequestBody final DeliveryRequest request) {
        DeliveryResponse response = courierService.deliverOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retrieves a delivery using its tracking ID.
     *
     * @param trackingId ID assigned to the delivery when it was created
     * @return the delivery with HTTP 200 OK
     */
    @GetMapping("/{trackingId}")
    public ResponseEntity<DeliveryResponse> getDelivery(@PathVariable final String trackingId) {
        return ResponseEntity.ok(courierService.getDeliveryByTrackingId(trackingId));
    }

    /**
     * Marks a delivery as delivered. The service only allows this
     * transition when the current status is IN_TRANSIT.
     *
     * @param trackingId ID of the delivery to complete
     * @return the updated delivery with HTTP 200 OK
     */
    @PostMapping("/{trackingId}/deliver")
    public ResponseEntity<DeliveryResponse> markAsDelivered(@PathVariable final String trackingId) {
        return ResponseEntity.ok(courierService.markDelivered(trackingId));
    }

    /**
     * Changes a delivery to the requested status, provided the transition
     * is allowed by the delivery state rules.
     *
     * @param trackingId ID of the delivery to update
     * @param targetStatus requested next status, sent as a JSON string
     *                     such as "ASSIGNED"
     * @return the updated delivery with HTTP 200 OK
     */
    @PatchMapping("/{trackingId}/status")
    public ResponseEntity<DeliveryResponse> updateDeliveryStatus(@PathVariable final String trackingId, @RequestBody final DeliveryStatus targetStatus) {
        return ResponseEntity.ok(courierService.updateStatus(trackingId, targetStatus));
    }
}
