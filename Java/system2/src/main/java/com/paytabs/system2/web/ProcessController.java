package com.paytabs.system2.web;

import com.paytabs.system2.dto.*;
import com.paytabs.system2.service.ProcessService;
import com.paytabs.system2.service.QueryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ProcessController {

    private final ProcessService processService;
    private final QueryService queryService;

    public ProcessController(ProcessService processService, QueryService queryService) {
        this.processService = processService;
        this.queryService = queryService;
    }

    /** Validates the card + PIN, checks the balance and processes a withdrawal / top-up. */
    @PostMapping("/process")
    public ProcessResponse process(@RequestBody ProcessRequest request) {
        return processService.process(request);
    }

    /** All transactions (used by the Super Admin page). */
    @GetMapping("/transactions")
    public List<TransactionView> transactions() {
        return queryService.allTransactions();
    }

    /** Balance + own transactions for one card (used by the Customer page). */
    @PostMapping("/account/summary")
    public AccountSummary summary(@RequestBody SummaryRequest request) {
        return queryService.summary(request.cardNumber());
    }
}
