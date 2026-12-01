package com.paytabs.system2.dto;

import java.math.BigDecimal;
import java.util.List;

public record AccountSummary(String cardHolder, String maskedCard, BigDecimal balance,
                             List<TransactionView> transactions) {
}
