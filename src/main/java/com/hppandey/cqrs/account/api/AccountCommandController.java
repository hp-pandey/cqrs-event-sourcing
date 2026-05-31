package com.hppandey.cqrs.account.api;

import com.hppandey.cqrs.account.command.AccountCommandHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/commands/accounts")
@RequiredArgsConstructor
public class AccountCommandController {

    private final AccountCommandHandler handler;

    @PostMapping
    public ResponseEntity<Map<String, String>> open(@RequestBody Map<String, String> body) {
        String id = handler.openAccount(body.get("owner"), new BigDecimal(body.getOrDefault("initialDeposit", "0")));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("accountId", id));
    }

    @PostMapping("/{id}/deposit")
    public ResponseEntity<Void> deposit(@PathVariable String id, @RequestBody Map<String, String> body) {
        handler.deposit(id, new BigDecimal(body.get("amount")));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/withdraw")
    public ResponseEntity<Void> withdraw(@PathVariable String id, @RequestBody Map<String, String> body) {
        handler.withdraw(id, new BigDecimal(body.get("amount")));
        return ResponseEntity.noContent().build();
    }
}
