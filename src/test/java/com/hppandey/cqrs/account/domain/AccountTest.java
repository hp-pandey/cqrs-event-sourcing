package com.hppandey.cqrs.account.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

class AccountTest {

    @Test
    void openAccount_setsInitialBalance() {
        Account a = Account.open("acc-1", "Alice", new BigDecimal("500"));
        assertThat(a.getBalance()).isEqualByComparingTo("500");
        assertThat(a.getPendingEvents()).hasSize(1);
    }

    @Test
    void deposit_increasesBalance() {
        Account a = Account.open("acc-1", "Alice", new BigDecimal("100"));
        a.clearPendingEvents();
        a.deposit(new BigDecimal("50"));
        assertThat(a.getBalance()).isEqualByComparingTo("150");
    }

    @Test
    void withdraw_decreasesBalance() {
        Account a = Account.open("acc-1", "Alice", new BigDecimal("200"));
        a.clearPendingEvents();
        a.withdraw(new BigDecimal("80"));
        assertThat(a.getBalance()).isEqualByComparingTo("120");
    }

    @Test
    void withdraw_insufficientFunds_throws() {
        Account a = Account.open("acc-1", "Alice", new BigDecimal("50"));
        assertThatThrownBy(() -> a.withdraw(new BigDecimal("100")))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Insufficient");
    }

    @Test
    void reconstitute_rebuildsStateFromEvents() {
        Account original = Account.open("acc-1", "Alice", new BigDecimal("300"));
        original.deposit(new BigDecimal("100"));
        original.withdraw(new BigDecimal("50"));

        // Simulate reconstitution from stored events
        Account restored = Account.reconstitute(original.getPendingEvents().stream()
            .filter(e -> e instanceof AccountEvent)
            .map(e -> (AccountEvent) e)
            .toList());
        assertThat(restored.getBalance()).isEqualByComparingTo("350");
    }
}
