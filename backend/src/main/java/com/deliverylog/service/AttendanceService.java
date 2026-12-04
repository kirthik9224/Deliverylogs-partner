package com.deliverylog.service;

import com.deliverylog.dto.V2Dtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.PartnerAttendance;
import com.deliverylog.entity.Shift;
import com.deliverylog.entity.enums.AdherenceStatus;
import com.deliverylog.entity.enums.AvailabilityStatus;
import com.deliverylog.entity.enums.ShiftStatus;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ConflictException;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.repository.PartnerAttendanceRepository;
import com.deliverylog.repository.ShiftRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Manages partner daily attendance check-in/check-out and shift adherence metrics. */
@Service
public class AttendanceService {

    private static final int GRACE_MINUTES = 15;

    private final PartnerAttendanceRepository attendanceRepository;
    private final ShiftRepository shiftRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final ActivityLogService activityLogService;

    public AttendanceService(
            PartnerAttendanceRepository attendanceRepository,
            ShiftRepository shiftRepository,
            DeliveryPartnerRepository partnerRepository,
            ActivityLogService activityLogService) {
        this.attendanceRepository = attendanceRepository;
        this.shiftRepository = shiftRepository;
        this.partnerRepository = partnerRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public V2Dtos.AttendanceItemResponse checkIn(DeliveryPartner partner, V2Dtos.CheckInRequest request) {
        LocalDate today = LocalDate.now();
        if (attendanceRepository
                .findFirstByPartnerIdAndAttendanceDateAndCheckOutAtIsNullOrderByCheckInAtDesc(partner.getId(), today)
                .isPresent()) {
            throw new ConflictException("You are already checked in for today");
        }

        LocalDateTime now = LocalDateTime.now();
        Shift linkedShift = shiftRepository
                .findFirstByPartnerIdAndStatusOrderByActualStartDesc(partner.getId(), ShiftStatus.ACTIVE)
                .or(() -> shiftRepository.findFirstByPartnerIdAndStatusOrderByScheduledStartAsc(
                        partner.getId(), ShiftStatus.SCHEDULED))
                .filter(s -> s.getScheduledStart() != null
                        && s.getScheduledStart().toLocalDate().equals(today))
                .orElse(null);

        AdherenceStatus adherence = AdherenceStatus.ON_TIME;
        if (linkedShift != null && linkedShift.getScheduledStart() != null
                && now.isAfter(linkedShift.getScheduledStart().plusMinutes(GRACE_MINUTES))) {
            adherence = AdherenceStatus.LATE;
        }

        PartnerAttendance record = new PartnerAttendance();
        record.setPartner(partner);
        record.setShift(linkedShift);
        record.setAttendanceDate(today);
        record.setCheckInAt(now);
        record.setAdherenceStatus(adherence);
        record.setWorkedMinutes(0);
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            record.setNotes(request.notes().trim());
        }
        record = attendanceRepository.save(record);

        if (partner.getAvailabilityStatus() == AvailabilityStatus.OFFLINE) {
            partner.setAvailabilityStatus(AvailabilityStatus.ONLINE);
            partnerRepository.save(partner);
        }

        activityLogService.recordPartnerActivity(
                partner,
                "ATTENDANCE_CHECK_IN",
                record.getId(),
                "Checked In (" + adherence.name() + ")",
                linkedShift != null
                        ? "Checked in for shift \"" + linkedShift.getShiftTitle() + "\"."
                        : "Daily operational attendance check-in recorded.");

        return toItem(record);
    }

    @Transactional
    public V2Dtos.AttendanceItemResponse checkOut(DeliveryPartner partner, V2Dtos.CheckOutRequest request) {
        LocalDate today = LocalDate.now();
        PartnerAttendance record = attendanceRepository
                .findFirstByPartnerIdAndAttendanceDateAndCheckOutAtIsNullOrderByCheckInAtDesc(partner.getId(), today)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No open attendance check-in found for today"));

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime started = record.getCheckInAt() != null ? record.getCheckInAt() : now;
        int minutes = (int) Math.max(1, Duration.between(started, now).toMinutes());

        record.setCheckOutAt(now);
        record.setWorkedMinutes(minutes);
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            record.setNotes(request.notes().trim());
        }
        record = attendanceRepository.save(record);

        activityLogService.recordPartnerActivity(
                partner,
                "ATTENDANCE_CHECK_OUT",
                record.getId(),
                "Checked Out",
                "Logged " + minutes + " attendance minutes for " + today + ".");

        return toItem(record);
    }

    @Transactional(readOnly = true)
    public V2Dtos.PagedAttendanceResponse getPartnerAttendance(
            Long partnerId, LocalDate fromDate, LocalDate toDate, int page, int size) {
        LocalDate to = toDate != null ? toDate : LocalDate.now();
        LocalDate from = fromDate != null ? fromDate : to.minusDays(30);
        if (from.isAfter(to)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "'from' date cannot be after 'to' date");
        }

        Page<PartnerAttendance> result = attendanceRepository
                .findByPartnerIdAndAttendanceDateBetweenOrderByAttendanceDateDescCheckInAtDesc(
                        partnerId, from, to, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));

        List<PartnerAttendance> rangeAll = attendanceRepository
                .findByPartnerIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(partnerId, from, to);

        long onTime = rangeAll.stream().filter(a -> a.getAdherenceStatus() == AdherenceStatus.ON_TIME).count();
        long late = rangeAll.stream().filter(a -> a.getAdherenceStatus() == AdherenceStatus.LATE).count();
        int totalMinutes = rangeAll.stream().mapToInt(a -> a.getWorkedMinutes() != null ? a.getWorkedMinutes() : 0).sum();
        double adherencePct = rangeAll.isEmpty() ? 100.0 : Math.round((onTime * 1000.0) / rangeAll.size()) / 10.0;
        boolean currentlyCheckedIn = attendanceRepository
                .findFirstByPartnerIdAndAttendanceDateAndCheckOutAtIsNullOrderByCheckInAtDesc(partnerId, LocalDate.now())
                .isPresent();

        V2Dtos.AttendanceSummary summary = new V2Dtos.AttendanceSummary(
                rangeAll.size(), onTime, late, adherencePct, totalMinutes, currentlyCheckedIn);

        return new V2Dtos.PagedAttendanceResponse(
                result.getContent().stream().map(this::toItem).toList(),
                summary,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    private V2Dtos.AttendanceItemResponse toItem(PartnerAttendance a) {
        return new V2Dtos.AttendanceItemResponse(
                a.getId(),
                a.getShift() != null ? a.getShift().getId() : null,
                a.getShift() != null ? a.getShift().getShiftTitle() : null,
                a.getAttendanceDate(),
                a.getCheckInAt(),
                a.getCheckOutAt(),
                a.getAdherenceStatus(),
                a.getWorkedMinutes(),
                a.getNotes());
    }
}
