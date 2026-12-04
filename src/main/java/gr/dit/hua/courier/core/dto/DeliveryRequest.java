package gr.dit.hua.courier.core.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

/**
 * Validated request data required to create or idempotently replay a delivery.
 *
 * @param orderId Foodie order ID associated with the delivery
 * @param pickupAddress restaurant pickup address
 * @param deliveryAddress customer delivery address
 * @param customerPhone optional customer phone number
 * @param callbackUrl Foodie endpoint called when delivery is completed
 * @param idempotencyKey caller-provided key used to prevent duplicate deliveries
 */
public record DeliveryRequest(
        @NotNull(message = "Order ID is required")
        @Positive(message = "Order ID must be positive")
        Long orderId,

        @NotBlank(message = "Pickup address is required")
        @Size(max = 500)
        String pickupAddress,

        @NotBlank(message = "Delivery address is required")
        @Size(max = 500)
        String deliveryAddress,

        @Size(max = 20)
        String customerPhone,

        @NotBlank(message = "Callback URL is required")
        @URL(message = "Callback URL must be a valid URL")
        @Size(max = 2048)
        String callbackUrl,

        @NotBlank
        @Size(min = 6, max = 128)
        String idempotencyKey
) {}
