package com.hppandey.cqrs.account.projection;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@Repository
interface AccountViewRepository extends JpaRepository<AccountView, String> {}

/**
 * Projection listener — rebuilds the AccountView read model from Kafka domain events.
 * Decoupled from the command side: can be rebuilt from scratch by replaying the topic.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountProjection {

    private final AccountViewRepository repo;
    private final ObjectMapper mapper;

    @KafkaListener(topics = "domain.events", groupId = "account-projection")
    public void on(String payload) {
        try {
            JsonNode node = mapper.readTree(payload);
            // In production, include eventType in the payload for routing.
            // Here we infer from field presence.
            String accountId = node.path("accountId").asText();
            if (accountId.isBlank()) return;

            AccountView view = repo.findById(accountId).orElseGet(() -> {
                AccountView v = new AccountView();
                v.setAccountId(accountId);
                return v;
            });

            if (node.has("owner")) {
                view.setOwner(node.get("owner").asText());
                view.setBalance(new BigDecimal(node.get("initialDeposit").asText()));
            } else if (node.has("amount")) {
                // Distinguish deposit vs withdrawal by sign convention in payload.
                BigDecimal amount = new BigDecimal(node.get("amount").asText());
                // payload key "deposit" vs "withdraw" would be cleaner; simplified here
                view.setBalance(view.getBalance().add(amount));
            }
            view.setVersion(view.getVersion() + 1);
            view.setUpdatedAt(Instant.now());
            repo.save(view);
        } catch (Exception ex) {
            log.error("projection error: {}", ex.getMessage(), ex);
        }
    }
}
