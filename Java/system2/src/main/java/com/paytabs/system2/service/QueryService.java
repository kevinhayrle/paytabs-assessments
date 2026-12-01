package com.paytabs.system2.service;

import com.paytabs.system2.dto.AccountSummary;
import com.paytabs.system2.dto.TransactionView;
import com.paytabs.system2.model.Card;
import com.paytabs.system2.repo.CardRepository;
import com.paytabs.system2.repo.TransactionLogRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Read-only lookups used by the web UI (via System 1). */
@Service
public class QueryService {

    private final CardRepository cards;
    private final TransactionLogRepository logs;
    private final CryptoService crypto;

    public QueryService(CardRepository cards, TransactionLogRepository logs, CryptoService crypto) {
        this.cards = cards;
        this.logs = logs;
        this.crypto = crypto;
    }

    @Transactional(readOnly = true)
    public List<TransactionView> allTransactions() {
        return logs.findAllByOrderByIdDesc().stream().map(TransactionView::from).toList();
    }

    @Transactional(readOnly = true)
    public AccountSummary summary(String cardNumber) {
        if (cardNumber == null || cardNumber.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "card_number is required");
        }
        String hash = crypto.cardLookupHash(cardNumber);
        Card card = cards.findByCardNumberHash(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid card"));
        List<TransactionView> txns = logs.findByCardHashOrderByIdDesc(hash).stream().map(TransactionView::from).toList();
        return new AccountSummary(card.getCardHolder(), card.getMaskedNumber(), card.getBalance(), txns);
    }
}
