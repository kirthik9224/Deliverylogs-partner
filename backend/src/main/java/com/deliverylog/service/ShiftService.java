package com.deliverylog.service;

import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.Shift;
import com.deliverylog.entity.enums.AvailabilityStatus;
import com.deliverylog.entity.enums.NotificationCategory;
import com.deliverylog.entity.enums.ShiftStatus;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.repository.ShiftRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final DeliveryLogMapper mapper;

    public ShiftService(
            ShiftRepository shiftRepository,
            DeliveryPartnerRepository partnerRepository,
            NotificationService notificationService,
            ActivityLogService activityLogService,
            DeliveryLogMapper mapper) {
        this.shiftRepository = shiftRepository;
        this.partnerRepository = partnerRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<PartnerDtos.ShiftResponse> getShifts(Long partnerId) {
        return getShifts(partnerId, 0, 50);
    }

    @Transactional(readOnly = true)
    public List<PartnerDtos.ShiftResponse> getShifts(Long partnerId, int page, int size) {
        return shiftRepository.findByPartnerIdOrderByScheduledStartDesc(
                        partnerId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)))
                .getContent().stream()
                .map(mapper::toShiftResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PartnerDtos.ShiftResponse getActiveShift(Long partnerId) {
        return shiftRepository.findFirstByPartnerIdAndStatusOrderByActualStartDesc(partnerId, ShiftStatus.ACTIVE)
                .map(mapper::toShiftResponse)
                .orElse(null);
    }

    @Transactional
    public PartnerDtos.ShiftResponse startShift(DeliveryPartner partner, PartnerDtos.StartShiftRequest request) {
        if (shiftRepository.findFirstByPartnerIdAndStatusOrderByActualStartDesc(partner.getId(), ShiftStatus.ACTIVE).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "You already have an active shift in progress");
        }

        LocalDateTime now = LocalDateTime.now();
        Shift shift;
        if (request != null && request.shiftId() != null) {
            shift = shiftRepository.findById(request.shiftId())
                    .filter(s -> s.getPartner().getId().equals(partner.getId()))
                    .orElseThrow(() -> new ResourceNotFoundException("Scheduled shift not found"));
            if (shift.getStatus() != ShiftStatus.SCHEDULED) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Only scheduled shifts can be started");
            }
        } else {
            shift = new Shift();
            shift.setPartner(partner);
            shift.setShiftTitle(request != null && request.shiftTitle() != null && !request.shiftTitle().isBlank()
                    ? request.shiftTitle().trim() : "On-Demand Delivery Shift");
            shift.setScheduledStart(now);
            shift.setScheduledEnd(now.plusHours(4));
        }

        shift.setActualStart(now);
        shift.setStatus(ShiftStatus.ACTIVE);
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            shift.setNotes(request.notes().trim());
        }
        shift = shiftRepository.save(shift);

        partner.setAvailabilityStatus(AvailabilityStatus.ONLINE);
        partnerRepository.save(partner);

        notificationService.createNotification(
                partner.getUser(),
                null,
                NotificationCategory.SHIFT,
                "Shift Started",
                "Your shift \"" + shift.getShiftTitle() + "\" is now active. You are marked ONLINE.");

        return mapper.toShiftResponse(shift);
    }

    @Transactional
    public PartnerDtos.ShiftResponse endShift(DeliveryPartner partner, PartnerDtos.EndShiftRequest request) {
        Shift shift;
        if (request != null && request.shiftId() != null) {
            shift = shiftRepository.findById(request.shiftId())
                    .filter(s -> s.getPartner().getId().equals(partner.getId()))
                    .orElseThrow(() -> new ResourceNotFoundException("Shift not found"));
        } else {
            shift = shiftRepository.findFirstByPartnerIdAndStatusOrderByActualStartDesc(partner.getId(), ShiftStatus.ACTIVE)
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No active shift to end"));
        }

        if (shift.getStatus() != ShiftStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected shift is not active");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime started = shift.getActualStart() != null ? shift.getActualStart() : now;
        int minutes = (int) Math.max(1, Duration.between(started, now).toMinutes());

        shift.setActualEnd(now);
        shift.setWorkingMinutes(minutes);
        shift.setStatus(ShiftStatus.COMPLETED);
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            shift.setNotes(request.notes().trim());
        }
        shift = shiftRepository.save(shift);

        partner.setAvailabilityStatus(AvailabilityStatus.OFFLINE);
        partnerRepository.save(partner);

        notificationService.createNotification(
                partner.getUser(),
                null,
                NotificationCategory.SHIFT,
                "Shift Completed",
                "Shift \"" + shift.getShiftTitle() + "\" ended. Logged " + minutes + " working minutes.");

        activityLogService.recordPartnerActivity(
                partner, "SHIFT_COMPLETED", shift.getId(),
                "Completed Shift: " + shift.getShiftTitle(),
                "Logged " + minutes + " working minutes.");

        return mapper.toShiftResponse(shift);
    }

    @Transactional
    public PartnerDtos.ShiftResponse scheduleShift(
            DeliveryPartner partner, PartnerDtos.ScheduleShiftRequest request) {
        if (!request.scheduledEnd().isAfter(request.scheduledStart())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Shift end time must be after start time");
        }
        List<Shift> overlaps = shiftRepository.findOverlappingShifts(
                partner.getId(),
                EnumSet.of(ShiftStatus.SCHEDULED, ShiftStatus.ACTIVE),
                request.scheduledStart(),
                request.scheduledEnd());
        if (!overlaps.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Shift overlaps with an existing scheduled or active shift");
        }

        Shift shift = new Shift();
        shift.setPartner(partner);
        shift.setShiftTitle(request.shiftTitle().trim());
        shift.setScheduledStart(request.scheduledStart());
        shift.setScheduledEnd(request.scheduledEnd());
        shift.setStatus(ShiftStatus.SCHEDULED);
        shift.setWorkingMinutes(0);
        if (request.notes() != null && !request.notes().isBlank()) {
            shift.setNotes(request.notes().trim());
        }
        shift = shiftRepository.save(shift);
        return mapper.toShiftResponse(shift);
    }

    @Transactional
    public PartnerDtos.ShiftResponse cancelShift(DeliveryPartner partner, Long shiftId) {
        Shift shift = shiftRepository.findById(shiftId)
                .filter(s -> s.getPartner().getId().equals(partner.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Scheduled shift not found"));
        if (shift.getStatus() != ShiftStatus.SCHEDULED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only scheduled shifts can be cancelled");
        }
        shift.setStatus(ShiftStatus.CANCELLED);
        shift = shiftRepository.save(shift);

        notificationService.createNotification(
                partner.getUser(),
                null,
                NotificationCategory.SHIFT,
                "Shift Cancelled",
                "Scheduled shift \"" + shift.getShiftTitle() + "\" was cancelled.");
        return mapper.toShiftResponse(shift);
    }
}
