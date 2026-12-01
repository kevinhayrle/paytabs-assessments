package com.paytabs.system2;

import com.paytabs.system2.service.CryptoService;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class CryptoServiceTest {

    private final CryptoService crypto = new CryptoService(
            Base64.getEncoder().encodeToString(new byte[32]),
            Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes()));

    @Test
    void pinIsHashedWithSha256AndVerifies() {
        String salt = crypto.newSalt();
        String hash = crypto.hashPin("1234", salt);

        assertEquals(64, hash.length(), "SHA-256 gives 64 hex characters");
        assertNotEquals("1234", hash);
        assertTrue(crypto.pinMatches("1234", salt, hash));
        assertFalse(crypto.pinMatches("4321", salt, hash));
    }

    @Test
    void samePinWithDifferentSaltGivesDifferentHash() {
        assertNotEquals(crypto.hashPin("1234", crypto.newSalt()), crypto.hashPin("1234", crypto.newSalt()));
    }

    @Test
    void cardNumberEncryptionRoundTrips() {
        String number = "4111111111111111";
        String encrypted = crypto.encrypt(number);

        assertNotEquals(number, encrypted);
        assertFalse(encrypted.contains(number));
        assertEquals(number, crypto.decrypt(encrypted));
        assertNotEquals(crypto.encrypt(number), crypto.encrypt(number), "random IV: same input, different output");
    }

    @Test
    void cardLookupHashIsStable() {
        assertEquals(crypto.cardLookupHash("4111111111111111"), crypto.cardLookupHash("4111111111111111"));
        assertNotEquals(crypto.cardLookupHash("4111111111111111"), crypto.cardLookupHash("4222222222222222"));
    }
}
