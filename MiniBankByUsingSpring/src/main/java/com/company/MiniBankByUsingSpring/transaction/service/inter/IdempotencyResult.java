package com.company.MiniBankByUsingSpring.transaction.service.inter;

public record IdempotencyResult(boolean replayed, int responseStatus, String responseMessage) {

    public static IdempotencyResult acquired() {
        return new IdempotencyResult(false, 0, null);
    }

    public static IdempotencyResult replayed(int responseStatus, String responseMessage) {
        return new IdempotencyResult(true, responseStatus, responseMessage);
    }
}
