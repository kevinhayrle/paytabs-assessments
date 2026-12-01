package com.paytabs.system2.dto;

import com.paytabs.system2.model.TransactionLog;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

public record TransactionView(Long id, String timestamp, String card, String type, BigDecimal amount,
                              String status, String message, BigDecimal balanceAfter) {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static TransactionView from(TransactionLog t) {
        return new TransactionView(t.getId(), t.getCreatedAt().format(FORMAT), t.getMaskedCard(), t.getType(),
                t.getAmount(), t.getStatus(), t.getMessage(), t.getBalanceAfter());
    }
}
