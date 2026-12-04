package com.deliverylog.controller;

import com.deliverylog.config.AppProperties;
import com.deliverylog.service.OperationsSchedulerService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Secured internal cron endpoint for triggering shift reminders when waking from sleep. */
@RestController
@RequestMapping("/api/internal/jobs")
public class InternalJobController {

    private final OperationsSchedulerService schedulerService;
    private final AppProperties appProperties;

    public InternalJobController(
            OperationsSchedulerService schedulerService,
            AppProperties appProperties) {
        this.schedulerService = schedulerService;
        this.appProperties = appProperties;
    }

    @PostMapping("/shift-reminders")
    public ResponseEntity<Map<String, Object>> triggerShiftReminders(
            @RequestHeader(value = "X-Cron-Secret", required = false) String providedSecret) {
        String expected = appProperties.getCronSecret();
        if (expected == null || expected.isBlank() || providedSecret == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized cron trigger"));
        }
        boolean valid = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSecret.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized cron trigger"));
        }
        int dispatched = schedulerService.sendUpcomingShiftReminders();
        return ResponseEntity.ok(Map.of("dispatched", dispatched));
    }
}
