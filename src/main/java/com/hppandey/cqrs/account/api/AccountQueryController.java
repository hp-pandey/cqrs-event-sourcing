package com.hppandey.cqrs.account.api;

import com.hppandey.cqrs.account.projection.AccountView;
import com.hppandey.cqrs.eventstore.StoredEvent;
import com.hppandey.cqrs.eventstore.EventStore;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Repository
interface AccountViewRepo extends JpaRepository<AccountView, String> {}

@RestController
@RequestMapping("/queries/accounts")
@RequiredArgsConstructor
public class AccountQueryController {

    private final AccountViewRepo viewRepo;
    private final EventStore eventStore;

    @GetMapping("/{id}")
    public ResponseEntity<AccountView> getView(@PathVariable String id) {
        return viewRepo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<StoredEvent>> getHistory(@PathVariable String id) {
        List<StoredEvent> events = eventStore.load(id);
        if (events.isEmpty()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(events);
    }
}
