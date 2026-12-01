package com.paytabs.system2.repo;

import com.paytabs.system2.model.Card;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CardRepository extends JpaRepository<Card, Long> {

    Optional<Card> findByCardNumberHash(String cardNumberHash);

    /** Locks the row so two simultaneous withdrawals cannot both spend the same money. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Card c where c.cardNumberHash = :hash")
    Optional<Card> findByHashForUpdate(@Param("hash") String hash);
}
