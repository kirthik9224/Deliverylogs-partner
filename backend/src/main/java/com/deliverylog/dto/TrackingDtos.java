package com.deliverylog.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class TrackingDtos {

    private TrackingDtos() {}

    public record LocationPointResponse(
        Long id,
        BigDecimal latitude,
        BigDecimal longitude,
        String sourceMode,
        BigDecimal speedKmh,
        LocalDateTime recordedAt
    ) {}

    public record UpdateLocationRequest(
        @NotNull(message = "Latitude is required") BigDecimal latitude,
        @NotNull(message = "Longitude is required") BigDecimal longitude,
        String sourceMode,
        BigDecimal speedKmh
    ) {}

    public record TrackingResponse(
        OrderDtos.OrderResponse order,
        LocationPointResponse currentLocation,
        List<LocationPointResponse> routeHistory,
        String trackingMode,
        String trackingNotice,
        BigDecimal remainingDistanceKm,
        Integer estimatedArrivalMinutes
    ) {}
}
