package com.paytabs.system1.web;

import com.paytabs.system1.dto.ProcessResponse;
import com.paytabs.system1.dto.TransactionRequest;
import com.paytabs.system1.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    /** Public API: accepts a withdrawal / top-up request. */
    @PostMapping("/transaction")
    public ResponseEntity<ProcessResponse> transaction(@RequestBody TransactionRequest request) {
        return service.handle(request);
    }

    /** Body is not valid JSON, or amount is not a number. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProcessResponse> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(400).body(ProcessResponse.declined("Malformed request body"));
    }
}
