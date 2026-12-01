package com.paytabs.system1;

import com.paytabs.system1.client.System2Client;
import com.paytabs.system1.dto.AccountSummary;
import com.paytabs.system1.dto.ProcessResponse;
import com.paytabs.system1.dto.TransactionView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Tests the role-based UI. System 2 is replaced by a mock. */
@SpringBootTest
@AutoConfigureMockMvc
class UiSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    System2Client system2;

    private static TransactionView view(long id, String card, String type, String amount, String status, String message) {
        TransactionView v = new TransactionView();
        v.setId(id);
        v.setTimestamp("2026-12-01 10:00:00");
        v.setCard(card);
        v.setType(type);
        v.setAmount(new BigDecimal(amount));
        v.setStatus(status);
        v.setMessage(message);
        return v;
    }

    @Test
    void anonymousUserIsSentToLogin() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/customer")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void superAdminSeesAllTransactions() throws Exception {
        when(system2.allTransactions()).thenReturn(List.of(
                view(2, "4222********2222", "topup", "20.00", "SUCCESS", "Top-up successful"),
                view(1, "4111********1111", "withdraw", "500.00", "DECLINED", "Invalid PIN")));

        mvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("4111********1111")))
                .andExpect(content().string(containsString("4222********2222")))
                .andExpect(content().string(containsString("Invalid PIN")));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotOpenAdminPage() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void adminCannotOpenCustomerPage() throws Exception {
        mvc.perform(get("/customer")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "customer1", roles = "CUSTOMER")
    void customerSeesOwnBalanceAndTransactionsOnly() throws Exception {
        AccountSummary summary = new AccountSummary();
        summary.setCardHolder("Aarav Sharma");
        summary.setMaskedCard("4111********1111");
        summary.setBalance(new BigDecimal("5000.00"));
        summary.setTransactions(List.of(view(1, "4111********1111", "topup", "100.00", "SUCCESS", "Top-up successful")));
        when(system2.summary("4111111111111111")).thenReturn(summary);

        mvc.perform(get("/customer"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aarav Sharma")))
                .andExpect(content().string(containsString("5,000.00")))
                .andExpect(content().string(containsString("Top-up successful")))
                .andExpect(content().string(not(containsString("4222********2222"))));
    }

    @Test
    @WithMockUser(username = "customer1", roles = "CUSTOMER")
    void customerCanTopUp() throws Exception {
        when(system2.process(argThat(r -> r != null))).thenReturn(
                ProcessResponse.success("Top-up successful", 5L, new BigDecimal("5100.00")));

        mvc.perform(post("/customer/topup").with(csrf()).param("amount", "100").param("pin", "1234"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer"))
                .andExpect(flash().attribute("flashOk", true))
                .andExpect(flash().attribute("flashMessage", "Top-up successful"));

        verify(system2).process(argThat(r -> r.type().equals("topup")
                && r.cardNumber().equals("4111111111111111")
                && r.amount().compareTo(new BigDecimal("100")) == 0));
    }

    @Test
    @WithMockUser(username = "customer1", roles = "CUSTOMER")
    void topUpWithWrongPinShowsTheDeclineReason() throws Exception {
        when(system2.process(argThat(r -> r != null))).thenReturn(ProcessResponse.declined("Invalid PIN"));

        mvc.perform(post("/customer/topup").with(csrf()).param("amount", "100").param("pin", "0000"))
                .andExpect(redirectedUrl("/customer"))
                .andExpect(flash().attribute("flashOk", false))
                .andExpect(flash().attribute("flashMessage", "Invalid PIN"));
    }
}
