package com.paytabs.system1.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.paytabs.system1.util.Masking;

import java.math.BigDecimal;

/** The JSON body of POST /transaction. */
public record TransactionRequest(@JsonProperty("card_number") String cardNumber,
                                 String pin,
                                 BigDecimal amount,
                                 String type) {

    /** toString is overridden so the PIN and full card number can never end up in a log line. */
    @Override
    public String toString() {
        return "TransactionRequest[card=" + Masking.maskCard(cardNumber) + ", type=" + type + ", amount=" + amount + "]";
    }
}
