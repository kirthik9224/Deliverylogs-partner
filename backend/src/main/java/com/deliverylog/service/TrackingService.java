package com.deliverylog.service;

import com.deliverylog.dto.OrderDtos;
import com.deliverylog.dto.TrackingDtos;
import com.deliverylog.entity.DeliveryLocation;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.Order;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.DeliveryLocationRepository;
import com.deliverylog.repository.OrderRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackingService {

    private final OrderRepository orderRepository;
    private final DeliveryLocationRepository locationRepository;
    private final OrderService orderService;
    private final DeliveryLogMapper mapper;

    public TrackingService(
            OrderRepository orderRepository,
            DeliveryLocationRepository locationRepository,
            OrderService orderService,
            DeliveryLogMapper mapper) {
        this.orderRepository = orderRepository;
        this.locationRepository = locationRepository;
        this.orderService = orderService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public TrackingDtos.TrackingResponse getTracking(DeliveryPartner partner, Long orderId) {
        OrderDtos.OrderResponse orderDto = orderService.getOrder(partner.getId(), orderId);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        List<DeliveryLocation> locations = locationRepository.findByOrderIdOrderByRecordedAtAsc(orderId);
        List<TrackingDtos.LocationPointResponse> routeHistory = locations.stream()
                .map(mapper::toLocationPointResponse)
                .toList();

        TrackingDtos.LocationPointResponse current = routeHistory.isEmpty()
                ? new TrackingDtos.LocationPointResponse(
                        null, order.getPickupLat(), order.getPickupLng(), "DEMO", BigDecimal.ZERO, LocalDateTime.now())
                : routeHistory.get(routeHistory.size() - 1);

        boolean toDropoff = order.getStatus() == OrderStatus.PICKUP_CONFIRMED
                || order.getStatus() == OrderStatus.IN_TRANSIT
                || order.getStatus() == OrderStatus.ARRIVED_AT_DROPOFF
                || order.getStatus() == OrderStatus.DELIVERED;

        BigDecimal targetLat = toDropoff ? order.getDropoffLat() : order.getPickupLat();
        BigDecimal targetLng = toDropoff ? order.getDropoffLng() : order.getPickupLng();

        double km = order.getStatus() == OrderStatus.DELIVERED
                ? 0.0
                : haversineKm(
                        current.latitude().doubleValue(), current.longitude().doubleValue(),
                        targetLat.doubleValue(), targetLng.doubleValue());

        BigDecimal remainingKm = BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP);
        int etaMinutes = order.getStatus() == OrderStatus.DELIVERED
                ? 0
                : Math.max(1, (int) Math.ceil((km / 24.0) * 60.0));

        String mode = current.sourceMode() != null ? current.sourceMode() : "DEMO";
        String notice = "GPS".equalsIgnoreCase(mode)
                ? "Using device Geolocation coordinates."
                : "DEMO MODE: Simulated route coordinates are displayed until live GPS & map API keys are configured.";

        return new TrackingDtos.TrackingResponse(
                orderDto, current, routeHistory, mode, notice, remainingKm, etaMinutes);
    }

    @Transactional
    public TrackingDtos.TrackingResponse recordLocation(
            DeliveryPartner partner, Long orderId, TrackingDtos.UpdateLocationRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (order.getAssignedPartner() == null || !order.getAssignedPartner().getId().equals(partner.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to track this order");
        }

        DeliveryLocation loc = new DeliveryLocation();
        loc.setOrder(order);
        loc.setPartner(partner);
        loc.setLatitude(request.latitude());
        loc.setLongitude(request.longitude());
        loc.setSourceMode(request.sourceMode() != null && !request.sourceMode().isBlank()
                ? request.sourceMode().trim().toUpperCase() : "DEMO");
        loc.setSpeedKmh(request.speedKmh() != null ? request.speedKmh() : new BigDecimal("22.00"));
        loc.setRecordedAt(LocalDateTime.now());
        locationRepository.save(loc);

        return getTracking(partner, orderId);
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }
}
