package com.hppandey.cqrs.account.command;

import com.hppandey.cqrs.account.domain.Account;
import com.hppandey.cqrs.account.domain.AccountEvent;
import com.hppandey.cqrs.eventstore.EventStore;
import com.hppandey.cqrs.eventstore.StoredEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountCommandHandler {

    private final EventStore eventStore;

    public String openAccount(String owner, BigDecimal initialDeposit) {
        String accountId = UUID.randomUUID().toString();
        Account account = Account.open(accountId, owner, initialDeposit);
        eventStore.append(accountId, "Account", account.getPendingEvents(), 0);
        return accountId;
    }

    public void deposit(String accountId, BigDecimal amount) {
        Account account = load(accountId);
        account.deposit(amount);
        eventStore.append(accountId, "Account", account.getPendingEvents(), account.getVersion() - 1);
    }

    public void withdraw(String accountId, BigDecimal amount) {
        Account account = load(accountId);
        account.withdraw(amount);
        eventStore.append(accountId, "Account", account.getPendingEvents(), account.getVersion() - 1);
    }

    private Account load(String accountId) {
        List<StoredEvent> stored = eventStore.load(accountId);
        if (stored.isEmpty()) throw new IllegalArgumentException("Account not found: " + accountId);
        List<AccountEvent> events = stored.stream().map(this::deserialize).toList();
        return Account.reconstitute(events);
    }

    private AccountEvent deserialize(StoredEvent se) {
        // In production: use Jackson polymorphic deserialization with eventType.
        // Simplified: parse JSON fields to reconstruct the correct record type.
        try {
            com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode n = m.readTree(se.getPayload());
            return switch (se.getEventType()) {
                case "AccountOpened" -> new AccountEvent.AccountOpened(
                    n.get("accountId").asText(), n.get("owner").asText(),
                    new BigDecimal(n.get("initialDeposit").asText()));
                case "MoneyDeposited" -> new AccountEvent.MoneyDeposited(
                    n.get("accountId").asText(), new BigDecimal(n.get("amount").asText()));
                case "MoneyWithdrawn" -> new AccountEvent.MoneyWithdrawn(
                    n.get("accountId").asText(), new BigDecimal(n.get("amount").asText()));
                default -> throw new IllegalArgumentException("Unknown event type: " + se.getEventType());
            };
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
