package com.paytabs.system2.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One row per processed request (successful or declined). Never contains a PIN. */
@Entity
@Table(name = "transaction_logs")
public class TransactionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "card_hash", length = 64)
    private String cardHash;

    @Column(name = "masked_card", length = 32)
    private String maskedCard;

    @Column(name = "txn_type", length = 20)
    private String type;

    @Column(name = "amount", precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "txn_status", nullable = false, length = 10)
    private String status;

    @Column(name = "txn_message", length = 200)
    private String message;

    @Column(name = "balance_after", precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    protected TransactionLog() {
    }

    public TransactionLog(String cardHash, String maskedCard, String type, BigDecimal amount,
                          String status, String message, BigDecimal balanceAfter) {
        this.createdAt = LocalDateTime.now();
        this.cardHash = cardHash;
        this.maskedCard = maskedCard;
        this.type = type;
        this.amount = amount;
        this.status = status;
        this.message = message;
        this.balanceAfter = balanceAfter;
    }

    public Long getId() { return id; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getCardHash() { return cardHash; }
    public String getMaskedCard() { return maskedCard; }
    public String getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
}
