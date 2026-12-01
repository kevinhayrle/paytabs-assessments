package com.paytabs.system2.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProcessResponse(String status, String message, Long transactionId, BigDecimal balance) {

    public static ProcessResponse success(String message, Long transactionId, BigDecimal balance) {
        return new ProcessResponse("SUCCESS", message, transactionId, balance);
    }

    public static ProcessResponse declined(String message, Long transactionId) {
        return new ProcessResponse("DECLINED", message, transactionId, null);
    }
}
