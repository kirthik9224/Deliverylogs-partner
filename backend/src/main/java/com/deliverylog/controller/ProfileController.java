package com.deliverylog.controller;

import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;
    private final PartnerLookupService lookupService;

    public ProfileController(ProfileService profileService, PartnerLookupService lookupService) {
        this.profileService = profileService;
        this.lookupService = lookupService;
    }

    @GetMapping
    public ResponseEntity<PartnerDtos.ProfileResponse> getProfile(
            @AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(profileService.getProfile(partner));
    }

    @PutMapping
    public ResponseEntity<PartnerDtos.ProfileResponse> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PartnerDtos.UpdateProfileRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(profileService.updateProfile(partner, request));
    }

    @PatchMapping("/availability")
    public ResponseEntity<PartnerDtos.ProfileResponse> updateAvailability(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PartnerDtos.AvailabilityRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(profileService.updateAvailability(partner, request.availabilityStatus()));
    }
}
