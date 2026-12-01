package com.paytabs.system2.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SummaryRequest(@JsonProperty("card_number") String cardNumber) {
    @Override
    public String toString() {
        return "SummaryRequest[card=****]";
    }
}
