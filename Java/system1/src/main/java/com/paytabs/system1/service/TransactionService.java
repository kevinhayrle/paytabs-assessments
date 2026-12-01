package com.paytabs.system1.service;

import com.paytabs.system1.client.BankUnavailableException;
import com.paytabs.system1.client.System2Client;
import com.paytabs.system1.dto.ProcessResponse;
import com.paytabs.system1.dto.TransactionRequest;
import com.paytabs.system1.util.Masking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/** System 1's job: validate the request, decide where it goes, and relay the answer. */
@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final System2Client system2;

    public TransactionService(System2Client system2) {
        this.system2 = system2;
    }

    public ResponseEntity<ProcessResponse> handle(TransactionRequest request) {
        // ---- Validation ----
        if (request == null || isBlank(request.cardNumber()) || isBlank(request.pin())
                || request.amount() == null || isBlank(request.type())) {
            return reply(400, ProcessResponse.declined("card_number, pin, amount and type are required"));
        }
        if (request.amount().signum() <= 0) {
            return reply(400, ProcessResponse.declined("Amount must be greater than 0"));
        }
        if (!request.type().equals("withdraw") && !request.type().equals("topup")) {
            return reply(400, ProcessResponse.declined("Type must be either 'withdraw' or 'topup'"));
        }

        // ---- Routing: only cards starting with '4' (Visa range) go to System 2 ----
        if (!request.cardNumber().startsWith("4")) {
            log.info("Declined {} on card {}: card range not supported", request.type(), Masking.maskCard(request.cardNumber()));
            return reply(422, ProcessResponse.declined("Card range not supported"));
        }

        try {
            ProcessResponse response = system2.process(request);
            int httpStatus = "SUCCESS".equals(response.status()) ? 200 : 422;
            return reply(httpStatus, response);
        } catch (BankUnavailableException e) {
            log.warn("System 2 unavailable: {}", e.getMessage());
            return reply(503, ProcessResponse.declined("Processing system unavailable, try again later"));
        }
    }

    private static ResponseEntity<ProcessResponse> reply(int status, ProcessResponse body) {
        return ResponseEntity.status(status).body(body);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
