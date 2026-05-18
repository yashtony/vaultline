package com.yashtony.vaultline.domain;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(name = "transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EntityListeners(AuditingEntityListener.class)
public class Transaction {

    public enum Type { DEBIT, CREDIT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    /** The other side of the transfer, when applicable. Null for deposits / withdrawals. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counterparty_id")
    private Account counterparty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    @Column(length = 64)
    private String category;

    @Column(length = 255)
    private String description;

    @Column(name = "amount_minor", nullable = false)
    private Long amountMinor;

    @Column(name = "balance_after_minor", nullable = false)
    private Long balanceAfterMinor;

    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "USD";

    /** Correlation id linking the debit and credit legs of a transfer. */
    @Column(length = 64)
    private String reference;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
