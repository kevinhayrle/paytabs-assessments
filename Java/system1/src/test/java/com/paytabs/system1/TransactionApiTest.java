package com.paytabs.system1;

import com.paytabs.system1.client.BankUnavailableException;
import com.paytabs.system1.client.System2Client;
import com.paytabs.system1.dto.ProcessResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests System 1's validation and routing. System 2 is replaced by a mock. */
@SpringBootTest
@AutoConfigureMockMvc
class TransactionApiTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    System2Client system2;

    private ResultActions send(String json) throws Exception {
        return mvc.perform(post("/transaction").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void missingPinIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"amount\":10,\"type\":\"topup\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("DECLINED"));
        verifyNoInteractions(system2);
    }

    @Test
    void missingCardNumberIsRejected() throws Exception {
        send("{\"pin\":\"1234\",\"amount\":10,\"type\":\"topup\"}").andExpect(status().isBadRequest());
        verifyNoInteractions(system2);
    }

    @Test
    void missingAmountIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"type\":\"topup\"}").andExpect(status().isBadRequest());
        verifyNoInteractions(system2);
    }

    @Test
    void missingTypeIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":10}").andExpect(status().isBadRequest());
        verifyNoInteractions(system2);
    }

    @Test
    void zeroAmountIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":0,\"type\":\"withdraw\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Amount must be greater than 0"));
        verifyNoInteractions(system2);
    }

    @Test
    void negativeAmountIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":-5,\"type\":\"withdraw\"}")
                .andExpect(status().isBadRequest());
        verifyNoInteractions(system2);
    }

    @Test
    void unknownTypeIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":10,\"type\":\"refund\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Type must be either 'withdraw' or 'topup'"));
        verifyNoInteractions(system2);
    }

    @Test
    void nonNumericAmountIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":\"abc\",\"type\":\"topup\"}")
                .andExpect(status().isBadRequest());
        verifyNoInteractions(system2);
    }

    @Test
    void cardNotStartingWithFourIsDeclinedWithoutCallingSystem2() throws Exception {
        send("{\"card_number\":\"5111111111111111\",\"pin\":\"1234\",\"amount\":10,\"type\":\"withdraw\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.message").value("Card range not supported"));
        verifyNoInteractions(system2);
    }

    @Test
    void visaCardIsRoutedToSystem2AndSuccessIsRelayed() throws Exception {
        when(system2.process(any())).thenReturn(ProcessResponse.success("Top-up successful", 1L, new BigDecimal("150.00")));

        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":50,\"type\":\"topup\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Top-up successful"));

        verify(system2, times(1)).process(any());
    }

    @Test
    void declineFromSystem2IsRelayed() throws Exception {
        when(system2.process(any())).thenReturn(ProcessResponse.declined("Invalid PIN"));

        send("{\"card_number\":\"4111111111111111\",\"pin\":\"0000\",\"amount\":50,\"type\":\"withdraw\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.message").value("Invalid PIN"));
    }

    @Test
    void system2DownGivesServiceUnavailable() throws Exception {
        when(system2.process(any())).thenThrow(new BankUnavailableException("down", null));

        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":50,\"type\":\"topup\"}")
                .andExpect(status().isServiceUnavailable());
    }
}
