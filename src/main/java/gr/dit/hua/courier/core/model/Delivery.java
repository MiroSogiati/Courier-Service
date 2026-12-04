package gr.dit.hua.courier.core.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.time.Instant;

/**
 * Persisted courier delivery, including its lifecycle, tracking details,
 * idempotency key, and callback destination.
 */
@Entity
@Table(name = "deliveries")
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Idempotency key is required")
    @Size(min = 6, max = 128, message = "Idempotency key must be between 6 and 128 characters")
    @Column(nullable = false, unique = true, length = 128)
    private String idempotencyKey;

    @NotBlank(message = "Tracking ID is required")
    @Size(min = 6, max = 64, message = "Tracking ID must be between 6 and 64 characters")
    @Column(nullable = false, unique = true, length = 64)
    private String trackingId;

    @NotNull(message = "Order ID is required")
    @Positive(message = "Order ID must be positive")
    @Column(nullable = false)
    private Long orderId;

    @NotBlank(message = "Pickup address is required")
    @Size(max = 500, message = "Pickup address cannot exceed 500 characters")
    @Column(nullable = false, length = 500)
    private String pickupAddress;

    @NotBlank(message = "Delivery address is required")
    @Size(max = 500, message = "Delivery address cannot exceed 500 characters")
    @Column(nullable = false, length = 500)
    private String deliveryAddress;

    @Pattern(regexp = "^\\+?[0-9 ()-]{7,20}$", message = "Invalid customer phone number")
    @Column(length = 20)
    private String customerPhone;

    @NotBlank(message = "Callback URL is required")
    @URL(message = "Callback URL must be a valid URL")
    @Size(max = 2048, message = "Callback URL is too long")
    @Column(nullable = false, length = 2048)
    private String callbackUrl;

    @NotNull(message = "Delivery status is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DeliveryStatus status;

    @PositiveOrZero(message = "Estimated minutes cannot be negative")
    @Column(nullable = false)
    private int estimatedMinutes;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant deliveredAt;

    /** Creates an empty entity instance for JPA. */
    public Delivery() {
    }

    /**
     * Creates a delivery with the supplied tracking and dispatch details.
     *
     * @param idempotencyKey caller-provided key used to prevent duplicate creation
     * @param trackingId public tracking identifier
     * @param orderId associated Foodie order ID
     * @param pickupAddress courier pickup location
     * @param deliveryAddress customer delivery location
     * @param customerPhone customer phone number, when provided
     * @param callbackUrl Foodie endpoint notified when delivery completes
     * @param status initial delivery status
     * @param estimatedMinutes estimated time to delivery, in minutes
     */
    public Delivery(String idempotencyKey, String trackingId, Long orderId, String pickupAddress, String deliveryAddress, String customerPhone, String callbackUrl,
                    DeliveryStatus status, int estimatedMinutes) {
        this.idempotencyKey = idempotencyKey;
        this.trackingId = trackingId;
        this.orderId = orderId;
        this.pickupAddress = pickupAddress;
        this.deliveryAddress = deliveryAddress;
        this.customerPhone = customerPhone;
        this.callbackUrl = callbackUrl;
        this.status = status;
        this.estimatedMinutes = estimatedMinutes;
    }

    /**
     * Initializes creation time and the default status before the entity is inserted.
     */
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (status == null) {
            status = DeliveryStatus.PENDING;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getTrackingId() {
        return trackingId;
    }

    public void setTrackingId(String trackingId) {
        this.trackingId = trackingId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getPickupAddress() {
        return pickupAddress;
    }

    public void setPickupAddress(String pickupAddress) {
        this.pickupAddress = pickupAddress;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getCallbackUrl() {
        return callbackUrl;
    }

    public void setCallbackUrl(String callbackUrl) {
        this.callbackUrl = callbackUrl;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public void setStatus(DeliveryStatus status) {
        this.status = status;
    }

    public int getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public void setEstimatedMinutes(int estimatedMinutes) {
        this.estimatedMinutes = estimatedMinutes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
    }
}
