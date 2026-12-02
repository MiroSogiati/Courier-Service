package gr.dit.hua.courier.core.model;

public enum DeliveryStatus {
    PENDING,
    ASSIGNED,
    PICKED_UP,
    IN_TRANSIT,
    DELIVERED,
    CANCELLED,
    FAILED;

    public boolean canTransitionTo(DeliveryStatus next) {
        if (next == null) {
            return false;
        }
        return switch (this) {
            case PENDING -> next == ASSIGNED || next == CANCELLED || next == FAILED;
            case ASSIGNED -> next == PICKED_UP || next == CANCELLED || next == FAILED;
            case PICKED_UP -> next == IN_TRANSIT || next == FAILED;
            case IN_TRANSIT -> next == DELIVERED || next == FAILED;
            case DELIVERED, CANCELLED, FAILED -> false;
        };
    }
}