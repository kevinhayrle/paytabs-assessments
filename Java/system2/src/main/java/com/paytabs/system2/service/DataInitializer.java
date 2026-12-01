package com.paytabs.system2.service;

import com.paytabs.system2.model.Card;
import com.paytabs.system2.model.CardStatus;
import com.paytabs.system2.repo.CardRepository;
import com.paytabs.system2.util.Masking;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Seeds the in-memory database with demo cards every time the app starts. */
@Component
public class DataInitializer implements CommandLineRunner {

    private final CardRepository cards;
    private final CryptoService crypto;

    public DataInitializer(CardRepository cards, CryptoService crypto) {
        this.cards = cards;
        this.crypto = crypto;
    }

    @Override
    public void run(String... args) {
        seed("4111111111111111", "Aarav Sharma", "1234", "5000.00", CardStatus.ACTIVE);
        seed("4222222222222222", "Priya Nair", "4321", "1500.00", CardStatus.ACTIVE);
        seed("4333333333333333", "Blocked Customer", "1111", "100.00", CardStatus.BLOCKED);
    }

    private void seed(String number, String holder, String pin, String balance, CardStatus status) {
        Card card = new Card();
        card.setCardNumberEncrypted(crypto.encrypt(number));
        card.setCardNumberHash(crypto.cardLookupHash(number));
        card.setMaskedNumber(Masking.maskCard(number));
        card.setCardHolder(holder);
        String salt = crypto.newSalt();
        card.setPinSalt(salt);
        card.setPinHash(crypto.hashPin(pin, salt));
        card.setBalance(new BigDecimal(balance));
        card.setStatus(status);
        cards.save(card);
    }
}
