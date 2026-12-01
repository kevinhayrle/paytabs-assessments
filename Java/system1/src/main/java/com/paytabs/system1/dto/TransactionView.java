package com.paytabs.system1.dto;

import java.math.BigDecimal;

/** One row in a transaction table (plain class with getters so Thymeleaf can read it). */
public class TransactionView {
    private Long id;
    private String timestamp;
    private String card;
    private String type;
    private BigDecimal amount;
    private String status;
    private String message;
    private BigDecimal balanceAfter;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    public String getCard() { return card; }
    public void setCard(String card) { this.card = card; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(BigDecimal balanceAfter) { this.balanceAfter = balanceAfter; }
}
