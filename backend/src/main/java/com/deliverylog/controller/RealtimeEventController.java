package com.deliverylog.controller;

import com.deliverylog.dto.V2Dtos;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.RealtimeEventService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Authenticated SSE subscription endpoint using single-use short-lived stream tickets. */
@RestController
@RequestMapping("/api/events")
public class RealtimeEventController {

    private final RealtimeEventService realtimeEventService;

    public RealtimeEventController(RealtimeEventService realtimeEventService) {
        this.realtimeEventService = realtimeEventService;
    }

    @PostMapping("/ticket")
    public ResponseEntity<V2Dtos.StreamTicketResponse> issueStreamTicket(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(realtimeEventService.issueTicket(principal.getUserId(), principal.getRole()));
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam String ticket) {
        return realtimeEventService.subscribe(ticket);
    }
}
