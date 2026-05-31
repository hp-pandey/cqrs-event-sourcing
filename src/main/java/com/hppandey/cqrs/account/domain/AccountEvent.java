package com.hppandey.cqrs.account.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hppandey.cqrs.eventstore.DomainEvent;

import java.math.BigDecimal;
import java.util.Map;

public sealed interface AccountEvent extends DomainEvent
    permits AccountEvent.AccountOpened, AccountEvent.MoneyDeposited, AccountEvent.MoneyWithdrawn {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    record AccountOpened(String accountId, String owner, BigDecimal initialDeposit) implements AccountEvent {
        public String toJson() { return toJsonMap(Map.of("accountId", accountId, "owner", owner, "initialDeposit", initialDeposit)); }
    }

    record MoneyDeposited(String accountId, BigDecimal amount) implements AccountEvent {
        public String toJson() { return toJsonMap(Map.of("accountId", accountId, "amount", amount)); }
    }

    record MoneyWithdrawn(String accountId, BigDecimal amount) implements AccountEvent {
        public String toJson() { return toJsonMap(Map.of("accountId", accountId, "amount", amount)); }
    }

    private static String toJsonMap(Map<String, Object> m) {
        try { return MAPPER.writeValueAsString(m); } catch (Exception e) { throw new RuntimeException(e); }
    }
}
