package com.paytabs.system2.service;

import com.paytabs.system2.dto.ProcessRequest;
import com.paytabs.system2.dto.ProcessResponse;
import com.paytabs.system2.model.Card;
import com.paytabs.system2.model.CardStatus;
import com.paytabs.system2.model.TransactionLog;
import com.paytabs.system2.repo.CardRepository;
import com.paytabs.system2.repo.TransactionLogRepository;
import com.paytabs.system2.util.Masking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@Service
public class ProcessService {

    private static final Logger log = LoggerFactory.getLogger(ProcessService.class);

    private final CardRepository cards;
    private final TransactionLogRepository logs;
    private final CryptoService crypto;

    public ProcessService(CardRepository cards, TransactionLogRepository logs, CryptoService crypto) {
        this.cards = cards;
        this.logs = logs;
        this.crypto = crypto;
    }

    @Transactional
    public ProcessResponse process(ProcessRequest req) {
        // System 2 re-checks its input: it must not blindly trust System 1.
        if (req == null || isBlank(req.cardNumber()) || isBlank(req.pin()) || req.amount() == null || isBlank(req.type())) {
            return ProcessResponse.declined("Invalid request", null);
        }
        String type = req.type();
        if (!type.equals("withdraw") && !type.equals("topup")) {
            return ProcessResponse.declined("Invalid transaction type", null);
        }
        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) {
            return ProcessResponse.declined("Invalid amount", null);
        }

        String hash = crypto.cardLookupHash(req.cardNumber());
        String masked = Masking.maskCard(req.cardNumber());

        // 1. Does the card exist?
        Optional<Card> found = cards.findByHashForUpdate(hash);
        if (found.isEmpty()) {
            return decline(hash, masked, type, amount, "Invalid card");
        }
        Card card = found.get();

        // 2. Is the card usable?
        if (card.getStatus() == CardStatus.BLOCKED) {
            return decline(hash, masked, type, amount, "Card blocked");
        }

        // 3. Is the PIN right? (hash the typed PIN and compare with the stored hash)
        if (!crypto.pinMatches(req.pin(), card.getPinSalt(), card.getPinHash())) {
            return decline(hash, masked, type, amount, "Invalid PIN");
        }

        // 4. Move the money
        BigDecimal newBalance;
        String message;
        if (type.equals("withdraw")) {
            if (card.getBalance().compareTo(amount) < 0) {
                return decline(hash, masked, type, amount, "Insufficient balance");
            }
            newBalance = card.getBalance().subtract(amount);
            message = "Withdrawal successful";
        } else {
            newBalance = card.getBalance().add(amount);
            message = "Top-up successful";
        }
        card.setBalance(newBalance);
        cards.save(card);

        TransactionLog saved = logs.save(new TransactionLog(hash, masked, type, amount, "SUCCESS", message, newBalance));
        log.info("Processed {} {} on card {}: SUCCESS", type, amount, masked);
        return ProcessResponse.success(message, saved.getId(), newBalance);
    }

    private ProcessResponse decline(String hash, String masked, String type, BigDecimal amount, String reason) {
        TransactionLog saved = logs.save(new TransactionLog(hash, masked, type, amount, "DECLINED", reason, null));
        log.info("Processed {} {} on card {}: DECLINED ({})", type, amount, masked, reason);
        return ProcessResponse.declined(reason, saved.getId());
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
