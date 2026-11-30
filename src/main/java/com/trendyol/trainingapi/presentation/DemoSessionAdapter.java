package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.application.port.out.SessionPort;
import com.trendyol.trainingapi.domain.valueobject.SessionInfo;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps the original session endpoints usable without Redis during a JPA presentation. */
@Component @Profile("demo")
public class DemoSessionAdapter implements SessionPort {
    private record Entry(SessionInfo info, Instant expiresAt) {}
    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();
    public SessionInfo save(SessionInfo info) {
        entries.put(info.getId(), new Entry(info, Instant.now().plusSeconds(info.getExpiration())));
        return info;
    }
    public Optional<SessionInfo> findById(String id) {
        var entry = entries.get(id);
        if (entry == null) return Optional.empty();
        if (entry.expiresAt().isBefore(Instant.now())) { entries.remove(id, entry); return Optional.empty(); }
        return Optional.of(entry.info());
    }
    public Optional<SessionInfo> findByUserName(String name) {
        return entries.keySet().stream().map(this::findById).flatMap(Optional::stream)
                .filter(info -> name.equals(info.getUserName())).findFirst();
    }
    public void deleteById(String id) { entries.remove(id); }
}
