package models;

public enum OrderStatus {
    CREATED,
    PENDING_PAYMENT,
    PAID,
    SHIPPED,
    DELIVERED,
    FAILED,
    CANCELLED;

    public boolean canTransitionTo(OrderStatus next) {
        switch (this) {
            case CREATED:          return next == PENDING_PAYMENT || next == CANCELLED;
            case PENDING_PAYMENT:  return next == PAID || next == FAILED || next == CANCELLED;
            case PAID:             return next == SHIPPED || next == CANCELLED;
            case SHIPPED:          return next == DELIVERED;
            case DELIVERED:        return false;
            case FAILED:           return false;
            case CANCELLED:        return false;
            default:               return false;
        }
    }
}
