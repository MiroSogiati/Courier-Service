package gr.dit.hua.courier.core.model;

/**
 * Lifecycle states supported by a courier delivery.
 */
public enum DeliveryStatus {
    PENDING,
    ASSIGNED,
    PICKED_UP,
    IN_TRANSIT,
    DELIVERED,
    CANCELLED,
    FAILED;

    /**
     * Checks whether this state may transition directly to the requested state.
     * Terminal states do not allow further transitions.
     *
     * @param next requested next state
     * @return {@code true} when the transition is allowed; otherwise {@code false}
     */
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
