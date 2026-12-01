package main

import (
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"log"
	"net/http"
	"strconv"
	"strings"
	"sync"
	"time"
)

// Money is an amount in cents. Integers avoid floating-point rounding errors.
type Money int64

// MarshalJSON writes 800 for 80000 cents and 800.5 / 800.55 for fractional values.
func (m Money) MarshalJSON() ([]byte, error) {
	v := int64(m)
	if v%100 == 0 {
		return []byte(strconv.FormatInt(v/100, 10)), nil
	}
	return []byte(fmt.Sprintf("%d.%02d", v/100, v%100)), nil
}

const maxAmountDigits = 12     // at most 12 digits before the decimal point
const maxBalance Money = 1e17 // guard against int64 overflow

// parseCents converts a JSON number such as "200" or "250.50" to cents.
// It rejects exponents, more than 2 decimals and absurdly large values.
func parseCents(s string) (Money, bool) {
	neg := false
	if strings.HasPrefix(s, "-") {
		neg = true
		s = s[1:]
	}
	whole, frac := s, ""
	if i := strings.IndexByte(s, '.'); i >= 0 {
		whole, frac = s[:i], s[i+1:]
	}
	if whole == "" || len(whole) > maxAmountDigits || len(frac) > 2 {
		return 0, false
	}
	for _, c := range whole + frac {
		if c < '0' || c > '9' {
			return 0, false
		}
	}
	w, err := strconv.ParseInt(whole, 10, 64)
	if err != nil {
		return 0, false
	}
	for len(frac) < 2 {
		frac += "0"
	}
	f, _ := strconv.ParseInt(frac, 10, 64)
	cents := w*100 + f
	if neg {
		cents = -cents
	}
	return Money(cents), true
}

type Card struct {
	CardNumber string
	CardHolder string
	PinHash    string
	Balance    Money
	Status     string
}

type Transaction struct {
	TransactionID string    `json:"transactionId"`
	CardNumber    string    `json:"cardNumber"`
	Type          string    `json:"type"`
	Amount        Money     `json:"amount"`
	Status        string    `json:"status"`
	Timestamp     time.Time `json:"timestamp"`
}

type TxRequest struct {
	CardNumber string  `json:"cardNumber"`
	Pin        string  `json:"pin"`
	Type       string  `json:"type"`
	Amount     json.Number `json:"amount"`
}

type TxResponse struct {
	Status   string   `json:"status"`
	RespCode string   `json:"respCode"`
	Balance  *Money   `json:"balance,omitempty"`
	Message  string   `json:"message,omitempty"`
}

type Store struct {
	mu           sync.RWMutex
	cards        map[string]*Card
	transactions map[string][]Transaction
	nextID       int
}

func hashPIN(pin string) string {
	sum := sha256.Sum256([]byte(pin))
	return hex.EncodeToString(sum[:])
}

func NewStore() *Store {
	s := &Store{
		cards:        make(map[string]*Card),
		transactions: make(map[string][]Transaction),
	}
	s.cards["4123456789012345"] = &Card{"4123456789012345", "John Doe", hashPIN("1234"), 100000, "ACTIVE"}
	s.cards["4999888877776666"] = &Card{"4999888877776666", "Jane Smith", hashPIN("4321"), 5000, "ACTIVE"}
	s.cards["4555666677778888"] = &Card{"4555666677778888", "Blocked User", hashPIN("1111"), 50000, "BLOCKED"}
	return s
}

// record adds a history entry. The caller must already hold the write lock.
func (s *Store) record(card, txType string, amount Money, status string) {
	s.nextID++
	s.transactions[card] = append(s.transactions[card], Transaction{
		TransactionID: fmt.Sprintf("TXN%06d", s.nextID),
		CardNumber:    card,
		Type:          txType,
		Amount:        amount,
		Status:        status,
		Timestamp:     time.Now(),
	})
}

func fail(code, msg string) TxResponse {
	return TxResponse{Status: "FAILED", RespCode: code, Message: msg}
}

func (s *Store) Process(req TxRequest) TxResponse {
	s.mu.Lock()
	defer s.mu.Unlock()

	card, ok := s.cards[req.CardNumber]
	if !ok {
		return fail("05", "Invalid card")
	}
	if card.Status != "ACTIVE" {
		s.record(card.CardNumber, req.Type, 0, "FAILED")
		return fail("62", "Card is blocked")
	}
	amount, amountOK := parseCents(req.Amount.String())
	if hashPIN(req.Pin) != card.PinHash {
		s.record(card.CardNumber, req.Type, amount, "FAILED")
		return fail("06", "Invalid PIN")
	}
	if req.Type != "withdraw" && req.Type != "topup" {
		s.record(card.CardNumber, req.Type, amount, "FAILED")
		return fail("12", "Invalid transaction type")
	}
	if !amountOK || amount <= 0 {
		s.record(card.CardNumber, req.Type, 0, "FAILED")
		return fail("13", "Invalid amount")
	}

	if req.Type == "withdraw" {
		if card.Balance < amount {
			s.record(card.CardNumber, req.Type, amount, "FAILED")
			return fail("99", "Insufficient balance")
		}
		card.Balance -= amount
	} else {
		if card.Balance+amount > maxBalance {
			s.record(card.CardNumber, req.Type, 0, "FAILED")
			return fail("13", "Invalid amount")
		}
		card.Balance += amount
	}

	s.record(card.CardNumber, req.Type, amount, "SUCCESS")
	bal := card.Balance
	return TxResponse{Status: "SUCCESS", RespCode: "00", Balance: &bal}
}

func (s *Store) Balance(cardNumber string) (Money, bool) {
	s.mu.RLock()
	defer s.mu.RUnlock()
	card, ok := s.cards[cardNumber]
	if !ok {
		return 0, false
	}
	return card.Balance, true
}

func (s *Store) History(cardNumber string) ([]Transaction, bool) {
	s.mu.RLock()
	defer s.mu.RUnlock()
	if _, ok := s.cards[cardNumber]; !ok {
		return nil, false
	}
	list := make([]Transaction, len(s.transactions[cardNumber]))
	copy(list, s.transactions[cardNumber])
	return list, true
}

func writeJSON(w http.ResponseWriter, status int, v any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	json.NewEncoder(w).Encode(v)
}

func (s *Store) handleTransaction(w http.ResponseWriter, r *http.Request) {
	r.Body = http.MaxBytesReader(w, r.Body, 1<<20)
	var req TxRequest
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		writeJSON(w, http.StatusBadRequest, fail("30", "Invalid request format"))
		return
	}
	writeJSON(w, http.StatusOK, s.Process(req))
}

func (s *Store) handleBalance(w http.ResponseWriter, r *http.Request) {
	cardNumber := r.PathValue("cardNumber")
	bal, ok := s.Balance(cardNumber)
	if !ok {
		writeJSON(w, http.StatusNotFound, fail("05", "Invalid card"))
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{
		"cardNumber": cardNumber,
		"balance":    bal,
	})
}

func (s *Store) handleHistory(w http.ResponseWriter, r *http.Request) {
	cardNumber := r.PathValue("cardNumber")
	list, ok := s.History(cardNumber)
	if !ok {
		writeJSON(w, http.StatusNotFound, fail("05", "Invalid card"))
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{
		"cardNumber":   cardNumber,
		"transactions": list,
	})
}

// logging prints only the method and path. Request bodies (which hold the PIN) are never logged.
func logging(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		log.Printf("%s %s", r.Method, r.URL.Path)
		next.ServeHTTP(w, r)
	})
}

func main() {
	store := NewStore()

	mux := http.NewServeMux()
	mux.HandleFunc("POST /api/transaction", store.handleTransaction)
	mux.HandleFunc("GET /api/card/balance/{cardNumber}", store.handleBalance)
	mux.HandleFunc("GET /api/card/transactions/{cardNumber}", store.handleHistory)

	log.Println("Transaction engine listening on http://localhost:8080")
	log.Fatal(http.ListenAndServe(":8080", logging(mux)))
}