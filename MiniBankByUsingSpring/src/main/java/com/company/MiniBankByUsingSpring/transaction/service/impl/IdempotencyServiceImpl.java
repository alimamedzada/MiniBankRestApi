package com.company.MiniBankByUsingSpring.transaction.service.impl;

import com.company.MiniBankByUsingSpring.transaction.entity.IdempotencyRecord;
import com.company.MiniBankByUsingSpring.transaction.entity.IdempotencyStatus;
import com.company.MiniBankByUsingSpring.transaction.exception.IdempotencyConflictException;
import com.company.MiniBankByUsingSpring.transaction.repository.IdempotencyRecordRepository;
import com.company.MiniBankByUsingSpring.transaction.service.inter.IdempotencyResult;
import com.company.MiniBankByUsingSpring.transaction.service.inter.IdempotencyServiceInter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class IdempotencyServiceImpl implements IdempotencyServiceInter {

    private static final int MAX_KEY_LENGTH = 128;

    private final IdempotencyRecordRepository idempotencyRepository;

    public IdempotencyServiceImpl(IdempotencyRecordRepository idempotencyRepository) {
        this.idempotencyRepository = idempotencyRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public IdempotencyResult tryAcquireLock(
            String idempotencyKey,
            String username,
            String endpoint,
            String requestHash) {
        String normalizedKey = normalizeKey(idempotencyKey);

        Optional<IdempotencyRecord> existingOpt =
                idempotencyRepository.findByIdempotencyKeyAndUsername(normalizedKey, username);

        if (existingOpt.isPresent()) {
            IdempotencyRecord existing = existingOpt.get();
            if (existing.getExpiresAt() != null && existing.getExpiresAt().isBefore(LocalDateTime.now())) {
                idempotencyRepository.delete(existing);
                idempotencyRepository.flush();
            } else {
                return evaluateExistingRecord(existing, requestHash);
            }
        }

        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(normalizedKey);
        record.setUsername(username);
        record.setEndpoint(endpoint);
        record.setRequestHash(requestHash);
        record.setStatus(IdempotencyStatus.IN_PROGRESS);
        record.setCreatedAt(LocalDateTime.now());
        record.setExpiresAt(LocalDateTime.now().plusHours(24));

        idempotencyRepository.saveAndFlush(record);
        return IdempotencyResult.acquired();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public IdempotencyResult resolveExistingRecord(
            String idempotencyKey,
            String username,
            String requestHash) {
        String normalizedKey = normalizeKey(idempotencyKey);
        IdempotencyRecord existing = idempotencyRepository
                .findByIdempotencyKeyAndUsername(normalizedKey, username)
                .orElseThrow(() -> new IdempotencyConflictException(
                        "A concurrent request with this Idempotency-Key was detected. Please retry."));
        return evaluateExistingRecord(existing, requestHash);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompleted(
            String idempotencyKey,
            String username,
            int responseStatus,
            String responseMessage) {
        String normalizedKey = normalizeKey(idempotencyKey);
        idempotencyRepository.findByIdempotencyKeyAndUsername(normalizedKey, username)
                .ifPresent(record -> {
                    record.setStatus(IdempotencyStatus.COMPLETED);
                    record.setResponseStatus(responseStatus);
                    record.setResponseMessage(responseMessage);
                    idempotencyRepository.save(record);
                });
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void releaseLock(String idempotencyKey, String username) {
        String normalizedKey = normalizeKey(idempotencyKey);
        idempotencyRepository.deleteByIdempotencyKeyAndUsername(normalizedKey, username);
    }

    @Override
    public String computeRequestHash(Object... parts) {
        StringBuilder canonical = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                canonical.append('|');
            }
            Object part = parts[i];
            if (part == null) {
                canonical.append("NULL");
            } else if (part instanceof BigDecimal bd) {
                // Normalize BigDecimal scale so 100.0 and 100.00 produce the same fingerprint
                canonical.append(bd.stripTrailingZeros().toPlainString());
            } else {
                canonical.append(part.toString().trim());
            }
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available.", e);
        }
    }

    private IdempotencyResult evaluateExistingRecord(IdempotencyRecord existing, String requestHash) {
        if (!existing.getRequestHash().equals(requestHash)) {
            throw new IdempotencyConflictException(
                    "Idempotency-Key was already used with a different request payload.");
        }
        if (existing.getStatus() == IdempotencyStatus.IN_PROGRESS) {
            throw new IdempotencyConflictException(
                    "A request with this Idempotency-Key is already in progress. Please wait and retry.");
        }
        int status = existing.getResponseStatus() != null ? existing.getResponseStatus() : 200;
        return IdempotencyResult.replayed(status, existing.getResponseMessage());
    }

    private String normalizeKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key header cannot be blank.");
        }
        String trimmed = idempotencyKey.trim();
        if (trimmed.length() > MAX_KEY_LENGTH) {
            throw new IllegalArgumentException("Idempotency-Key exceeds maximum length of " + MAX_KEY_LENGTH + " characters.");
        }
        return trimmed;
    }
}
