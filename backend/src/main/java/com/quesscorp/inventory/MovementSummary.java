package com.quesscorp.inventory;

public record MovementSummary(long totalMovements, long totalInQuantity, long totalOutQuantity, long netQuantity) {
    public MovementSummary(long totalMovements, long totalInQuantity, long totalOutQuantity) {
        this(totalMovements, totalInQuantity, totalOutQuantity, totalInQuantity - totalOutQuantity);
    }
}
