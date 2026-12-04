package com.deliverylog.service;

import com.deliverylog.entity.Shift;
import com.deliverylog.entity.enums.NotificationCategory;
import com.deliverylog.entity.enums.ShiftStatus;
import com.deliverylog.repository.ShiftRepository;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Periodic idempotent scheduler emitting upcoming shift reminders without external job queues. */
@Service
public class OperationsSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(OperationsSchedulerService.class);

    private final ShiftRepository shiftRepository;
    private final NotificationService notificationService;
    private final RealtimeEventService realtimeEventService;

    public OperationsSchedulerService(
            ShiftRepository shiftRepository,
            NotificationService notificationService,
            RealtimeEventService realtimeEventService) {
        this.shiftRepository = shiftRepository;
        this.notificationService = notificationService;
        this.realtimeEventService = realtimeEventService;
    }

    @Scheduled(fixedDelay = 60_000L, initialDelay = 30_000L)
    @Transactional
    public int sendUpcomingShiftReminders() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime horizon = now.plusMinutes(30);
        List<Shift> upcoming = shiftRepository.findByStatusAndReminderSentFalseAndScheduledStartBetween(
                ShiftStatus.SCHEDULED, now.minusHours(2), horizon);
        for (Shift shift : upcoming) {
            shift.setReminderSent(true);
            shiftRepository.save(shift);
            var user = shift.getPartner().getUser();
            notificationService.createNotification(
                    user,
                    null,
                    NotificationCategory.SHIFT,
                    "Upcoming Shift Reminder",
                    "Your scheduled shift \"" + shift.getShiftTitle() + "\" starts soon (" + shift.getScheduledStart() + ").");
            realtimeEventService.publishToUser(
                    user.getId(),
                    "SHIFT_REMINDER",
                    Map.of("shiftId", shift.getId(), "shiftTitle", shift.getShiftTitle()));
        }
        if (!upcoming.isEmpty()) {
            log.info("Dispatched {} upcoming shift reminder notifications", upcoming.size());
        }
        return upcoming.size();
    }
}
