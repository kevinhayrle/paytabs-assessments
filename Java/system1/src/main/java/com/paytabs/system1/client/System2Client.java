package com.paytabs.system1.client;

import com.paytabs.system1.dto.AccountSummary;
import com.paytabs.system1.dto.ProcessResponse;
import com.paytabs.system1.dto.TransactionRequest;
import com.paytabs.system1.dto.TransactionView;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/** The only class that talks to System 2 over HTTP. */
@Component
public class System2Client {

    private final RestClient rest;

    public System2Client(@Value("${system2.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.rest = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    /** Forwards a transaction to System 2's /process endpoint. */
    public ProcessResponse process(TransactionRequest request) {
        try {
            ProcessResponse response = rest.post()
                    .uri("/process")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ProcessResponse.class);
            if (response == null) {
                throw new BankUnavailableException("Empty response from System 2", null);
            }
            return response;
        } catch (RestClientException e) {
            throw new BankUnavailableException("Processing system (System 2) is unavailable", e);
        }
    }

    /** All transactions, for the Super Admin page. */
    public List<TransactionView> allTransactions() {
        try {
            List<TransactionView> list = rest.get()
                    .uri("/transactions")
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<TransactionView>>() {
                    });
            return list == null ? List.of() : list;
        } catch (RestClientException e) {
            throw new BankUnavailableException("Could not load transactions from System 2", e);
        }
    }

    /** Balance and own transactions for one card, for the Customer page. */
    public AccountSummary summary(String cardNumber) {
        try {
            AccountSummary summary = rest.post()
                    .uri("/account/summary")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("card_number", cardNumber))
                    .retrieve()
                    .body(AccountSummary.class);
            if (summary == null) {
                throw new BankUnavailableException("Empty response from System 2", null);
            }
            return summary;
        } catch (RestClientException e) {
            throw new BankUnavailableException("Could not load account details from System 2", e);
        }
    }
}
