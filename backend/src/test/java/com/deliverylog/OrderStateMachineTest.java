package com.deliverylog;

import static org.junit.jupiter.api.Assertions.*;

import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.exception.InvalidStateTransitionException;
import com.deliverylog.service.OrderStateMachine;
import org.junit.jupiter.api.Test;

class OrderStateMachineTest {

    private final OrderStateMachine stateMachine = new OrderStateMachine();

    @Test
    void validLifecycleTransitionsAreAllowed() {
        assertDoesNotThrow(() -> stateMachine.validateTransition(OrderStatus.ASSIGNED, OrderStatus.ACCEPTED));
        assertDoesNotThrow(() -> stateMachine.validateTransition(OrderStatus.ASSIGNED, OrderStatus.REJECTED));
        assertDoesNotThrow(() -> stateMachine.validateTransition(OrderStatus.ACCEPTED, OrderStatus.NAVIGATING_TO_PICKUP));
        assertDoesNotThrow(() -> stateMachine.validateTransition(OrderStatus.NAVIGATING_TO_PICKUP, OrderStatus.ARRIVED_AT_PICKUP));
        assertDoesNotThrow(() -> stateMachine.validateTransition(OrderStatus.ARRIVED_AT_PICKUP, OrderStatus.PICKUP_CONFIRMED));
        assertDoesNotThrow(() -> stateMachine.validateTransition(OrderStatus.PICKUP_CONFIRMED, OrderStatus.IN_TRANSIT));
        assertDoesNotThrow(() -> stateMachine.validateTransition(OrderStatus.IN_TRANSIT, OrderStatus.ARRIVED_AT_DROPOFF));
        assertDoesNotThrow(() -> stateMachine.validateTransition(OrderStatus.ARRIVED_AT_DROPOFF, OrderStatus.DELIVERED));
    }

    @Test
    void skippingStagesOrMutatingTerminalStateThrowsException() {
        assertThrows(InvalidStateTransitionException.class,
                () -> stateMachine.validateTransition(OrderStatus.ASSIGNED, OrderStatus.DELIVERED));
        assertThrows(InvalidStateTransitionException.class,
                () -> stateMachine.validateTransition(OrderStatus.ACCEPTED, OrderStatus.PICKUP_CONFIRMED));
        assertThrows(InvalidStateTransitionException.class,
                () -> stateMachine.validateTransition(OrderStatus.DELIVERED, OrderStatus.IN_TRANSIT));
        assertThrows(InvalidStateTransitionException.class,
                () -> stateMachine.validateTransition(OrderStatus.REJECTED, OrderStatus.ACCEPTED));
    }
}
