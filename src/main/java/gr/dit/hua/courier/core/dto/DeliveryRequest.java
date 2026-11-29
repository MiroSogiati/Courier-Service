package gr.dit.hua.courier.core.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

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