package com.yashtony.vaultline.repository;

import com.yashtony.vaultline.domain.TransferIdempotency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransferIdempotencyRepository
        extends JpaRepository<TransferIdempotency, TransferIdempotency.Key> {

    Optional<TransferIdempotency> findByIdempotencyKeyAndUserId(String idempotencyKey, Long userId);
}
