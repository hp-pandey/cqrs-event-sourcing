package com.hppandey.cqrs.account.domain;

import com.hppandey.cqrs.eventstore.DomainEvent;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Account aggregate — state rebuilt by replaying events.
 * No setters; all mutations go through command handlers that produce events.
 */
public class Account {

    private String id;
    private String owner;
    private BigDecimal balance = BigDecimal.ZERO;
    private boolean active = true;
    private long version = 0;

    private final List<DomainEvent> pendingEvents = new ArrayList<>();

    private Account() {}

    // ── Reconstitute from event stream ──────────────────────────────────

    public static Account reconstitute(List<AccountEvent> events) {
        Account a = new Account();
        for (AccountEvent e : events) {
            a.apply(e);
        }
        return a;
    }

    // ── Command handlers ─────────────────────────────────────────────────

    public static Account open(String id, String owner, BigDecimal initialDeposit) {
        Account a = new Account();
        a.raise(new AccountEvent.AccountOpened(id, owner, initialDeposit));
        return a;
    }

    public void deposit(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Amount must be positive");
        if (!active) throw new IllegalStateException("Account is closed");
        raise(new AccountEvent.MoneyDeposited(id, amount));
    }

    public void withdraw(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Amount must be positive");
        if (!active) throw new IllegalStateException("Account is closed");
        if (balance.compareTo(amount) < 0) throw new IllegalStateException("Insufficient funds");
        raise(new AccountEvent.MoneyWithdrawn(id, amount));
    }

    // ── Event application (pure state transitions) ───────────────────────

    private void apply(AccountEvent e) {
        version++;
        switch (e) {
            case AccountEvent.AccountOpened o -> { id = o.accountId(); owner = o.owner(); balance = o.initialDeposit(); }
            case AccountEvent.MoneyDeposited d -> balance = balance.add(d.amount());
            case AccountEvent.MoneyWithdrawn w -> balance = balance.subtract(w.amount());
            default -> {}
        }
    }

    private void raise(AccountEvent e) {
        apply(e);
        pendingEvents.add(e);
    }

    // ── Accessors ────────────────────────────────────────────────────────

    public String getId() { return id; }
    public BigDecimal getBalance() { return balance; }
    public long getVersion() { return version; }
    public List<DomainEvent> getPendingEvents() { return List.copyOf(pendingEvents); }
    public void clearPendingEvents() { pendingEvents.clear(); }
}
