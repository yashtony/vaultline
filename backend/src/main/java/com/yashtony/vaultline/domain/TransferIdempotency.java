package com.yashtony.vaultline.domain;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * Idempotency tracking for money transfers.
 *
 * Stored with a composite primary key of (idempotencyKey, userId) so that
 * a retry of the same client request with the same key returns the original
 * transfer reference rather than executing a second debit.
 */
@Entity
@Table(name = "transfer_idempotency")
@IdClass(TransferIdempotency.Key.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EntityListeners(AuditingEntityListener.class)
public class TransferIdempotency {

    @Id
    @Column(name = "idempotency_key", length = 128, nullable = false)
    private String idempotencyKey;

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "transfer_ref", length = 64, nullable = false)
    private String transferRef;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Key implements Serializable {
        private String idempotencyKey;
        private Long userId;
    }
}
