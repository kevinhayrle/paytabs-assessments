package com.paytabs.system1.util;

public final class Masking {
    private Masking() {
    }

    /** 4111111111111111 -> 4111********1111 (safe to log). */
    public static String maskCard(String number) {
        if (number == null || number.length() < 8) {
            return "****";
        }
        return number.substring(0, 4) + "*".repeat(number.length() - 8) + number.substring(number.length() - 4);
    }
}
