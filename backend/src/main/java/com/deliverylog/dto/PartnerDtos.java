package com.deliverylog.dto;

import com.deliverylog.entity.enums.AvailabilityStatus;
import com.deliverylog.entity.enums.ConnectionStatus;
import com.deliverylog.entity.enums.PlatformName;
import com.deliverylog.entity.enums.ShiftStatus;
import com.deliverylog.util.InputValidationUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class PartnerDtos {

    private PartnerDtos() {}

    public record ProfileResponse(
        Long userId,
        Long partnerId,
        String partnerCode,
        String fullName,
        String email,
        String mobileNumber,
        String role,
        String vehicleType,
        String vehicleNumber,
        String licenseNumber,
        String city,
        String deliveryZone,
        AvailabilityStatus availabilityStatus,
        BigDecimal rating,
        Integer totalCompletedDeliveries,
        String profilePhotoUrl
    ) {}

    public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required") String fullName,
        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = InputValidationUtil.PHONE_REGEX, message = InputValidationUtil.PHONE_MESSAGE)
        String mobileNumber,
        @NotBlank(message = "Vehicle type is required") String vehicleType,
        @NotBlank(message = "Vehicle number is required") String vehicleNumber,
        String licenseNumber,
        String city,
        String deliveryZone,
        AvailabilityStatus availabilityStatus,
        String profilePhotoUrl
    ) {}

    public record AvailabilityRequest(@NotNull AvailabilityStatus availabilityStatus) {}

    public record PlatformAccountResponse(
        Long id,
        PlatformName platformName,
        String displayName,
        String externalAccountId,
        String displayHandle,
        ConnectionStatus connectionStatus,
        String integrationMode,
        LocalDateTime lastSyncedAt,
        String notice
    ) {}

    public record ConnectAccountRequest(
        @NotNull(message = "Platform name is required") PlatformName platformName,
        String displayHandle
    ) {}

    public record ShiftResponse(
        Long id,
        String shiftTitle,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd,
        LocalDateTime actualStart,
        LocalDateTime actualEnd,
        Integer workingMinutes,
        ShiftStatus status,
        String notes
    ) {}

    public record StartShiftRequest(
        Long shiftId,
        String shiftTitle,
        String notes
    ) {}

    public record EndShiftRequest(
        Long shiftId,
        String notes
    ) {}

    public record ScheduleShiftRequest(
        @NotBlank(message = "Shift title is required") String shiftTitle,
        @NotNull(message = "Scheduled start time is required") LocalDateTime scheduledStart,
        @NotNull(message = "Scheduled end time is required") LocalDateTime scheduledEnd,
        String notes
    ) {}
}
