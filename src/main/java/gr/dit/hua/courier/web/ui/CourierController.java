package gr.dit.hua.courier.web.ui;

import gr.dit.hua.courier.core.dto.DeliveryRequest;
import gr.dit.hua.courier.core.dto.DeliveryResponse;
import gr.dit.hua.courier.core.service.CourierService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/deliveries")
public class CourierController {

    private final CourierService courierService;

    public CourierController(final CourierService courierService) {
        this.courierService = courierService;
    }

    @PostMapping
    public ResponseEntity<DeliveryResponse> createDelivery(@Valid @RequestBody final DeliveryRequest request) {
        DeliveryResponse response = courierService.deliverOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{trackingId}")
    public ResponseEntity<DeliveryResponse> getDelivery(@PathVariable final String trackingId) {
        DeliveryResponse response = courierService.getDeliveryByTrackingId(trackingId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{trackingId}/deliver")
    public ResponseEntity<DeliveryResponse> markAsDelivered(@PathVariable final String trackingId) {
        DeliveryResponse response = courierService.markDelivered(trackingId);
        return ResponseEntity.ok(response);
    }





}