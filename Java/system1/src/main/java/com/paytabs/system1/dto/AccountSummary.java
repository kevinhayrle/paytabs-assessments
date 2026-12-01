package com.paytabs.system1.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** What the Customer page shows: card holder, masked card, balance and own transactions. */
public class AccountSummary {
    private String cardHolder;
    private String maskedCard;
    private BigDecimal balance;
    private List<TransactionView> transactions = new ArrayList<>();

    public String getCardHolder() { return cardHolder; }
    public void setCardHolder(String cardHolder) { this.cardHolder = cardHolder; }
    public String getMaskedCard() { return maskedCard; }
    public void setMaskedCard(String maskedCard) { this.maskedCard = maskedCard; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public List<TransactionView> getTransactions() { return transactions; }
    public void setTransactions(List<TransactionView> transactions) { this.transactions = transactions; }
}
