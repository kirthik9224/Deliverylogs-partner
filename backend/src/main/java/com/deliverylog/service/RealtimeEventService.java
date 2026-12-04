package com.deliverylog.service;

import com.deliverylog.dto.V2Dtos;
import com.deliverylog.entity.enums.Role;
import com.deliverylog.exception.ApiException;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Manages authenticated Server-Sent Events (SSE) subscriptions via short-lived single-use tickets
 * so long-lived JWT access tokens never appear in EventSource URLs.
 */
@Service
public class RealtimeEventService {

    private static final long TICKET_TTL_SECONDS = 60L;
    private static final long EMITTER_TIMEOUT_MS = 90_000L;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ConcurrentHashMap<String, StreamTicket> pendingTickets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>> userEmitters = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<SseEmitter> adminEmitters = new CopyOnWriteArrayList<>();

    public V2Dtos.StreamTicketResponse issueTicket(Long userId, Role role) {
        pruneExpiredTickets();
        byte[] raw = new byte[24];
        SECURE_RANDOM.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        pendingTickets.put(token, new StreamTicket(userId, role, Instant.now().plusSeconds(TICKET_TTL_SECONDS)));
        return new V2Dtos.StreamTicketResponse(token, TICKET_TTL_SECONDS);
    }

    public SseEmitter subscribe(String ticketToken) {
        if (ticketToken == null || ticketToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Stream ticket is required");
        }
        StreamTicket ticket = pendingTickets.remove(ticketToken.trim());
        if (ticket == null || ticket.expiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Stream ticket is invalid or expired");
        }

        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        userEmitters.computeIfAbsent(ticket.userId(), k -> new CopyOnWriteArrayList<>()).add(emitter);
        if (ticket.role() == Role.ADMIN) {
            adminEmitters.add(emitter);
        }

        Runnable cleanup = () -> removeEmitter(ticket.userId(), emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ex -> cleanup.run());

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of("status", "connected", "timestamp", Instant.now().toString())));
        } catch (IOException ex) {
            cleanup.run();
        }
        return emitter;
    }

    public void publishToUser(Long userId, String eventType, Object payload) {
        if (userId == null) {
            return;
        }
        List<SseEmitter> emitters = userEmitters.get(userId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        sendToEmitters(emitters, eventType, payload, userId);
    }

    public void publishToAdmins(String eventType, Object payload) {
        if (adminEmitters.isEmpty()) {
            return;
        }
        sendToEmitters(adminEmitters, eventType, payload, null);
    }

    private void sendToEmitters(List<SseEmitter> emitters, String eventType, Object payload, Long userId) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventType)
                        .data(payload));
            } catch (Exception ex) {
                if (userId != null) {
                    removeEmitter(userId, emitter);
                } else {
                    adminEmitters.remove(emitter);
                }
            }
        }
    }

    private void removeEmitter(Long userId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> list = userEmitters.get(userId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                userEmitters.remove(userId, list);
            }
        }
        adminEmitters.remove(emitter);
    }

    private void pruneExpiredTickets() {
        Instant now = Instant.now();
        pendingTickets.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(now));
    }

    private record StreamTicket(Long userId, Role role, Instant expiresAt) {}
}
