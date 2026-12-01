package com.paytabs.system1.web;

import com.paytabs.system1.client.BankUnavailableException;
import com.paytabs.system1.client.System2Client;
import com.paytabs.system1.dto.AccountSummary;
import com.paytabs.system1.dto.ProcessResponse;
import com.paytabs.system1.dto.TransactionRequest;
import com.paytabs.system1.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@Controller
public class UiController {

    private final System2Client system2;
    private final TransactionService transactions;
    private final CustomerDirectory directory;

    public UiController(System2Client system2, TransactionService transactions, CustomerDirectory directory) {
        this.system2 = system2;
        this.transactions = transactions;
        this.directory = directory;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /** After login, send each role to its own page. */
    @GetMapping("/")
    public String home(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        return admin ? "redirect:/admin" : "redirect:/customer";
    }

    // ---------------- Super Admin ----------------

    @GetMapping("/admin")
    public String admin(Model model, Principal principal) {
        model.addAttribute("username", principal.getName());
        try {
            model.addAttribute("transactions", system2.allTransactions());
        } catch (BankUnavailableException e) {
            model.addAttribute("transactions", List.of());
            model.addAttribute("error", e.getMessage());
        }
        return "admin";
    }

    // ---------------- Customer ----------------

    @GetMapping("/customer")
    public String customer(Model model, Principal principal) {
        model.addAttribute("username", principal.getName());
        try {
            AccountSummary summary = system2.summary(directory.cardFor(principal.getName()));
            model.addAttribute("summary", summary);
        } catch (BankUnavailableException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "customer";
    }

    /** The customer initiates a top-up; it goes through the same /transaction logic as the API. */
    @PostMapping("/customer/topup")
    public String topUp(@RequestParam String amount, @RequestParam String pin,
                        Principal principal, RedirectAttributes redirect) {
        BigDecimal value;
        try {
            value = new BigDecimal(amount.trim());
        } catch (NumberFormatException e) {
            redirect.addFlashAttribute("flashOk", false);
            redirect.addFlashAttribute("flashMessage", "Please enter a valid amount");
            return "redirect:/customer";
        }

        TransactionRequest request = new TransactionRequest(directory.cardFor(principal.getName()), pin, value, "topup");
        ResponseEntity<ProcessResponse> result = transactions.handle(request);
        ProcessResponse body = result.getBody();

        redirect.addFlashAttribute("flashOk", result.getStatusCode().is2xxSuccessful());
        redirect.addFlashAttribute("flashMessage", body == null ? "Unexpected error" : body.message());
        return "redirect:/customer";
    }
}
