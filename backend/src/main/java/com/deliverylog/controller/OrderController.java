package com.deliverylog.controller;

import com.deliverylog.dto.OrderDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.AnalyticsService;
import com.deliverylog.service.OrderService;
import com.deliverylog.service.PartnerLookupService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final AnalyticsService analyticsService;
    private final PartnerLookupService lookupService;

    public OrderController(
            OrderService orderService,
            AnalyticsService analyticsService,
            PartnerLookupService lookupService) {
        this.orderService = orderService;
        this.analyticsService = analyticsService;
        this.lookupService = lookupService;
    }

    @GetMapping("/assignments")
    public ResponseEntity<List<OrderDtos.OrderResponse>> getAssignments(
            @AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(orderService.getPendingAssignments(partner.getId()));
    }

    @GetMapping("/active")
    public ResponseEntity<List<OrderDtos.OrderResponse>> getActiveOrders(
            @AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(orderService.getActiveOrders(partner.getId()));
    }

    @GetMapping("/history")
    public ResponseEntity<OrderDtos.PagedOrdersResponse> getHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "ALL") String timing,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(orderService.getOrderHistory(partner.getId(), status, timing, q, page, size));
    }

    @GetMapping(value = "/history/export", produces = "text/csv")
    public ResponseEntity<String> exportHistoryCsv(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(required = false) String q) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        String csv = analyticsService.exportOrderHistoryCsv(partner.getId(), status, q);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=deliverylog-order-history.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv);
    }

    @GetMapping("/rejection-reasons")
    public ResponseEntity<List<OrderDtos.RejectionReasonResponse>> getRejectionReasons() {
        return ResponseEntity.ok(orderService.getRejectionReasons());
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDtos.OrderResponse> getOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(orderService.getOrder(partner.getId(), id));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<OrderDtos.OrderResponse> acceptOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(orderService.acceptOrder(partner, id));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<OrderDtos.OrderResponse> rejectOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody OrderDtos.RejectOrderRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(orderService.rejectOrder(partner, id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderDtos.OrderStatusUpdateResponse> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody OrderDtos.UpdateOrderStatusRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(orderService.updateOrderStatus(partner, id, request));
    }
}
