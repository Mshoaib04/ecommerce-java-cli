package com.ecommerce.model;

import java.util.EnumSet;
import java.util.Set;

public enum OrderState {
    CREATED {
        @Override public Set<OrderState> validTransitions() {
            return EnumSet.of(PENDING_PAYMENT, CANCELLED);
        }
    },
    PENDING_PAYMENT {
        @Override public Set<OrderState> validTransitions() {
            return EnumSet.of(PAID, FAILED);
        }
    },
    PAID {
        @Override public Set<OrderState> validTransitions() {
            return EnumSet.of(SHIPPED, CANCELLED);
        }
    },
    SHIPPED {
        @Override public Set<OrderState> validTransitions() {
            return EnumSet.of(DELIVERED);
        }
    },
    DELIVERED {
        @Override public Set<OrderState> validTransitions() {
            return EnumSet.noneOf(OrderState.class);
        }
    },
    FAILED {
        @Override public Set<OrderState> validTransitions() {
            return EnumSet.noneOf(OrderState.class);
        }
    },
    CANCELLED {
        @Override public Set<OrderState> validTransitions() {
            return EnumSet.noneOf(OrderState.class);
        }
    };

    public abstract Set<OrderState> validTransitions();

    public boolean canTransitionTo(OrderState next) {
        return validTransitions().contains(next);
    }

    public OrderState transitionTo(OrderState next) {
        if (!canTransitionTo(next)) {
            throw new IllegalStateException(
                    "Invalid transition: " + this + " → " + next);
        }
        return next;
    }
}
