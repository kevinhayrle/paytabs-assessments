package com.paytabs.system2.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.paytabs.system2.util.Masking;

import java.math.BigDecimal;

public record ProcessRequest(@JsonProperty("card_number") String cardNumber,
                             String pin,
                             BigDecimal amount,
                             String type) {

    /** toString is overridden so the PIN and full card number can never end up in a log line. */
    @Override
    public String toString() {
        return "ProcessRequest[card=" + Masking.maskCard(cardNumber) + ", type=" + type + ", amount=" + amount + "]";
    }
}
