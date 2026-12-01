package com.paytabs.system1.web;

import org.springframework.stereotype.Component;

import java.util.Map;

/** Which card belongs to which customer login (demo data, matches System 2's seed cards). */
@Component
public class CustomerDirectory {

    private static final Map<String, String> CARD_BY_USER = Map.of(
            "customer1", "4111111111111111",
            "customer2", "4222222222222222");

    public String cardFor(String username) {
        String card = CARD_BY_USER.get(username);
        if (card == null) {
            throw new IllegalStateException("No card is linked to user " + username);
        }
        return card;
    }
}
