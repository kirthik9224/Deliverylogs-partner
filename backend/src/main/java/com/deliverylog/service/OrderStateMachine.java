package com.deliverylog.service;

import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.exception.InvalidStateTransitionException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class OrderStateMachine {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(OrderStatus.ASSIGNED, EnumSet.of(OrderStatus.ACCEPTED, OrderStatus.REJECTED));
        ALLOWED_TRANSITIONS.put(OrderStatus.ACCEPTED, EnumSet.of(OrderStatus.NAVIGATING_TO_PICKUP, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.NAVIGATING_TO_PICKUP, EnumSet.of(OrderStatus.ARRIVED_AT_PICKUP, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.ARRIVED_AT_PICKUP, EnumSet.of(OrderStatus.PICKUP_CONFIRMED, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.PICKUP_CONFIRMED, EnumSet.of(OrderStatus.IN_TRANSIT, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.IN_TRANSIT, EnumSet.of(OrderStatus.ARRIVED_AT_DROPOFF, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.ARRIVED_AT_DROPOFF, EnumSet.of(OrderStatus.DELIVERED));
        ALLOWED_TRANSITIONS.put(OrderStatus.DELIVERED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED_TRANSITIONS.put(OrderStatus.REJECTED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED_TRANSITIONS.put(OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class));
    }

    public boolean canTransition(OrderStatus from, OrderStatus to) {
        if (from == null || to == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(from, EnumSet.noneOf(OrderStatus.class)).contains(to);
    }

    public void validateTransition(OrderStatus from, OrderStatus to) {
        if (!canTransition(from, to)) {
            throw new InvalidStateTransitionException(
                    "Invalid order status transition from " + from + " to " + to);
        }
    }
}
