package gr.dit.hua.courier.core.repository;
import gr.dit.hua.courier.core.model.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Provides database access to courier delivery records.
 */
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    /** Finds a delivery by its public tracking ID. */
    Optional<Delivery> findByTrackingId(String trackingId);

    /** Finds a delivery by the idempotency key supplied by the caller. */
    Optional<Delivery> findByIdempotencyKey(String idempotencyKey);
}
