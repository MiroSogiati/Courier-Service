package gr.dit.hua.courier.core.repository;
import gr.dit.hua.courier.core.model.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    Optional<Delivery> findByTrackingId(String trackingId);
    Optional<Delivery> findByIdempotencyKey(String idempotencyKey);
}