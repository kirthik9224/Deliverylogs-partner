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
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final NotificationService notificationService;
    private final DeliveryLogMapper mapper;

    public ShiftService(
            ShiftRepository shiftRepository,
            DeliveryPartnerRepository partnerRepository,
            NotificationService notificationService,
            DeliveryLogMapper mapper) {
        this.shiftRepository = shiftRepository;
        this.partnerRepository = partnerRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<PartnerDtos.ShiftResponse> getShifts(Long partnerId) {
        return shiftRepository.findByPartnerIdOrderByScheduledStartDesc(partnerId).stream()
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

        return mapper.toShiftResponse(shift);
    }
}
