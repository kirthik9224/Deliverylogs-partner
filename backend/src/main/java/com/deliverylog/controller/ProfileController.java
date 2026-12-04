package com.deliverylog.controller;

import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.PartnerProfilePhoto;
import com.deliverylog.entity.enums.Role;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.ProfileService;
import jakarta.validation.Valid;
import java.util.concurrent.TimeUnit;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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

    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PartnerDtos.ProfileResponse> uploadProfilePhoto(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("file") MultipartFile file) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(profileService.uploadProfilePhoto(partner, file));
    }

    @GetMapping("/photo")
    public ResponseEntity<byte[]> getProfilePhoto(@AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        PartnerProfilePhoto photo = profileService.getProfilePhoto(partner);
        return toImageResponse(photo);
    }

    @GetMapping("/photo/{partnerId}")
    public ResponseEntity<byte[]> getProfilePhotoByPartnerId(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long partnerId) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        PartnerProfilePhoto photo = profileService.getProfilePhotoForPartner(partner, isAdmin, partnerId);
        return toImageResponse(photo);
    }

    @DeleteMapping("/photo")
    public ResponseEntity<PartnerDtos.ProfileResponse> deleteProfilePhoto(
            @AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(profileService.deleteProfilePhoto(partner));
    }

    private ResponseEntity<byte[]> toImageResponse(PartnerProfilePhoto photo) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.noStore().mustRevalidate().sMaxAge(0, TimeUnit.SECONDS))
                .body(photo.getPhotoData());
    }
}
