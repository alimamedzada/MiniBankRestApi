package com.company.MiniBankByUsingSpring.transaction.service.inter;

public interface IdempotencyServiceInter {

    IdempotencyResult tryAcquireLock(String idempotencyKey, String username, String endpoint, String requestHash);

    IdempotencyResult resolveExistingRecord(String idempotencyKey, String username, String requestHash);

    void markCompleted(String idempotencyKey, String username, int responseStatus, String responseMessage);

    void releaseLock(String idempotencyKey, String username);

    String computeRequestHash(Object... parts);
}
