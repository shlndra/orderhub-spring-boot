package com.shailender.orderhub.order;

public enum OrderStatus {
    PLACED, SHIPPED, DELIVERED, CANCELLED;

    /** PLACED can ship or be cancelled, SHIPPED can only be delivered, and the rest are final. */
    public boolean canMoveTo(OrderStatus next) {
        return switch (this) {
            case PLACED -> next == SHIPPED || next == CANCELLED;
            case SHIPPED -> next == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
