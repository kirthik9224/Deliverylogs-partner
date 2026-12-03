package com.deliverylog.controller;

import com.deliverylog.dto.ComplaintDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final PartnerLookupService lookupService;

    public ReviewController(ReviewService reviewService, PartnerLookupService lookupService) {
        this.reviewService = reviewService;
        this.lookupService = lookupService;
    }

    @GetMapping
    public ResponseEntity<ComplaintDtos.ReviewsSummaryResponse> getReviews(
            @AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(reviewService.getReviews(partner.getId()));
    }

    @PostMapping("/order/{orderId}")
    public ResponseEntity<ComplaintDtos.OrderReviewResponse> submitReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long orderId,
            @Valid @RequestBody ComplaintDtos.CreateReviewRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.submitReview(partner, orderId, request));
    }
}
