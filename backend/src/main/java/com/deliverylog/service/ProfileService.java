package com.deliverylog.service;

import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.User;
import com.deliverylog.entity.enums.AvailabilityStatus;
import com.deliverylog.exception.ConflictException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final DeliveryLogMapper mapper;

    public ProfileService(
            UserRepository userRepository,
            DeliveryPartnerRepository partnerRepository,
            DeliveryLogMapper mapper) {
        this.userRepository = userRepository;
        this.partnerRepository = partnerRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PartnerDtos.ProfileResponse getProfile(DeliveryPartner partner) {
        return mapper.toProfileResponse(partner);
    }

    @Transactional
    public PartnerDtos.ProfileResponse updateProfile(
            DeliveryPartner partner, PartnerDtos.UpdateProfileRequest request) {
        User user = partner.getUser();
        String newMobile = request.mobileNumber().trim();
        if (!newMobile.equals(user.getMobileNumber()) && userRepository.existsByMobileNumber(newMobile)) {
            throw new ConflictException("Mobile number is already in use by another account");
        }

        user.setFullName(request.fullName().trim());
        user.setMobileNumber(newMobile);
        userRepository.save(user);

        partner.setVehicleType(request.vehicleType().trim());
        partner.setVehicleNumber(request.vehicleNumber().trim().toUpperCase());
        partner.setLicenseNumber(request.licenseNumber() != null ? request.licenseNumber().trim() : null);
        if (request.city() != null && !request.city().isBlank()) {
            partner.setCity(request.city().trim());
        }
        if (request.deliveryZone() != null && !request.deliveryZone().isBlank()) {
            partner.setDeliveryZone(request.deliveryZone().trim());
        }
        if (request.availabilityStatus() != null) {
            partner.setAvailabilityStatus(request.availabilityStatus());
        }
        if (request.profilePhotoUrl() != null) {
            partner.setProfilePhotoUrl(request.profilePhotoUrl().trim());
        }
        partner = partnerRepository.save(partner);
        return mapper.toProfileResponse(partner);
    }

    @Transactional
    public PartnerDtos.ProfileResponse updateAvailability(
            DeliveryPartner partner, AvailabilityStatus availabilityStatus) {
        partner.setAvailabilityStatus(availabilityStatus);
        partner = partnerRepository.save(partner);
        return mapper.toProfileResponse(partner);
    }
}
