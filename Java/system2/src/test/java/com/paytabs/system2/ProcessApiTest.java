package com.paytabs.system2;

import com.jayway.jsonpath.JsonPath;
import com.paytabs.system2.model.Card;
import com.paytabs.system2.repo.CardRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProcessApiTest {

    private static final String CARD = "4111111111111111";
    private static final String PIN = "1234";

    @Autowired
    MockMvc mvc;

    @Autowired
    CardRepository cards;

    private ResultActions process(String card, String pin, String amount, String type) throws Exception {
        String body = String.format("{\"card_number\":\"%s\",\"pin\":\"%s\",\"amount\":%s,\"type\":\"%s\"}",
                card, pin, amount, type);
        return mvc.perform(post("/process").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private BigDecimal balanceOf(String card) throws Exception {
        String json = mvc.perform(post("/account/summary")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"card_number\":\"" + card + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return new BigDecimal(JsonPath.read(json, "$.balance").toString());
    }

    @Test
    void successfulWithdrawalReducesBalance() throws Exception {
        BigDecimal before = balanceOf(CARD);

        process(CARD, PIN, "100.00", "withdraw")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Withdrawal successful"));

        assertEquals(0, before.subtract(new BigDecimal("100.00")).compareTo(balanceOf(CARD)));
    }

    @Test
    void successfulTopUpIncreasesBalance() throws Exception {
        BigDecimal before = balanceOf(CARD);

        process(CARD, PIN, "250.50", "topup")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Top-up successful"));

        assertEquals(0, before.add(new BigDecimal("250.50")).compareTo(balanceOf(CARD)));
    }

    @Test
    void invalidCardIsDeclined() throws Exception {
        process("4999999999999999", PIN, "10.00", "withdraw")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.message").value("Invalid card"));
    }

    @Test
    void invalidPinIsDeclinedAndBalanceUnchanged() throws Exception {
        BigDecimal before = balanceOf(CARD);

        process(CARD, "9999", "10.00", "withdraw")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.message").value("Invalid PIN"));

        assertEquals(0, before.compareTo(balanceOf(CARD)));
    }

    @Test
    void insufficientBalanceIsDeclinedAndBalanceUnchanged() throws Exception {
        BigDecimal before = balanceOf(CARD);

        process(CARD, PIN, "99999999.00", "withdraw")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.message").value("Insufficient balance"));

        assertEquals(0, before.compareTo(balanceOf(CARD)));
    }

    @Test
    void blockedCardIsDeclined() throws Exception {
        process("4333333333333333", "1111", "10.00", "withdraw")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.message").value("Card blocked"));
    }

    @Test
    void transactionsEndpointListsEverythingForTheAdmin() throws Exception {
        process(CARD, PIN, "1.00", "topup").andExpect(status().isOk());

        mvc.perform(get("/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").exists())
                .andExpect(jsonPath("$[0].card").value("4111********1111"));
    }

    @Test
    void pinsAndCardNumbersAreNeverStoredInPlainText() {
        for (Card card : cards.findAll()) {
            assertNotEquals("1234", card.getPinHash());
            assertNotEquals("4321", card.getPinHash());
            assertEquals(64, card.getPinHash().length());
            assertFalse(card.getCardNumberEncrypted().startsWith("4111"));
            assertFalse(card.getCardNumberEncrypted().contains("4111111111111111"));
        }
    }
}
