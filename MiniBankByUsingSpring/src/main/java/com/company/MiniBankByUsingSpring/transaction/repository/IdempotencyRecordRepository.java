package com.company.MiniBankByUsingSpring.transaction.repository;

import com.company.MiniBankByUsingSpring.transaction.entity.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, String> {

    Optional<IdempotencyRecord> findByIdempotencyKeyAndUsername(String idempotencyKey, String username);

    void deleteByIdempotencyKeyAndUsername(String idempotencyKey, String username);

    void deleteByExpiresAtBefore(LocalDateTime cutoff);
}
