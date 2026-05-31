package com.hppandey.cqrs.account.projection;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Denormalised read model rebuilt from the event stream.
 * Queries hit this table — never the event store.
 */
@Entity
@Table(name = "account_views")
@Data
@NoArgsConstructor
public class AccountView {

    @Id
    private String accountId;
    private String owner;
    private BigDecimal balance = BigDecimal.ZERO;
    private long version;
    private Instant updatedAt = Instant.now();
}
