package com.deliverylog.service;

import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.PartnerProfilePhoto;
import com.deliverylog.entity.User;
import com.deliverylog.entity.enums.AvailabilityStatus;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ConflictException;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.repository.PartnerProfilePhotoRepository;
import com.deliverylog.repository.UserRepository;
import com.deliverylog.util.InputValidationUtil;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileService {

    public static final long MAX_PHOTO_SIZE_BYTES = 2L * 1024 * 1024;

    private final UserRepository userRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final PartnerProfilePhotoRepository photoRepository;
    private final DeliveryLogMapper mapper;

    public ProfileService(
            UserRepository userRepository,
            DeliveryPartnerRepository partnerRepository,
            PartnerProfilePhotoRepository photoRepository,
            DeliveryLogMapper mapper) {
        this.userRepository = userRepository;
        this.partnerRepository = partnerRepository;
        this.photoRepository = photoRepository;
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
        String newMobile = InputValidationUtil.normalizeAndValidatePhone(request.mobileNumber());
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

    @Transactional
    public PartnerDtos.ProfileResponse uploadProfilePhoto(DeliveryPartner partner, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please select a JPG, JPEG, or PNG image file");
        }
        if (file.getSize() > MAX_PHOTO_SIZE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Profile photo size must not exceed 2 MB");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read uploaded image file");
        }

        if (bytes.length == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded image file is empty");
        }
        if (bytes.length > MAX_PHOTO_SIZE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Profile photo size must not exceed 2 MB");
        }

        String detectedContentType = detectAndVerifyImageContentType(bytes);

        PartnerProfilePhoto photo = photoRepository.findByPartnerId(partner.getId())
                .orElseGet(PartnerProfilePhoto::new);
        photo.setPartner(partner);
        photo.setContentType(detectedContentType);
        photo.setFileSize((long) bytes.length);
        photo.setPhotoData(bytes);
        photoRepository.save(photo);

        partner.setProfilePhotoUrl("/api/profile/photo?v=" + System.currentTimeMillis());
        partner = partnerRepository.save(partner);
        return mapper.toProfileResponse(partner);
    }

    @Transactional(readOnly = true)
    public PartnerProfilePhoto getProfilePhoto(DeliveryPartner partner) {
        return photoRepository.findByPartnerId(partner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Profile photo not found"));
    }

    @Transactional(readOnly = true)
    public PartnerProfilePhoto getProfilePhotoForPartner(DeliveryPartner authenticatedPartner, Long partnerId) {
        if (!authenticatedPartner.getId().equals(partnerId)) {
            throw new AccessDeniedException("Unauthorized access to another partner's profile photo");
        }
        return getProfilePhoto(authenticatedPartner);
    }

    @Transactional
    public PartnerDtos.ProfileResponse deleteProfilePhoto(DeliveryPartner partner) {
        photoRepository.deleteByPartnerId(partner.getId());
        partner.setProfilePhotoUrl(null);
        partner = partnerRepository.save(partner);
        return mapper.toProfileResponse(partner);
    }

    private String detectAndVerifyImageContentType(byte[] bytes) {
        String mimeType;
        if (isJpeg(bytes)) {
            mimeType = "image/jpeg";
        } else if (isPng(bytes)) {
            mimeType = "image/png";
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Unsupported file format. Only valid JPG, JPEG, and PNG images are allowed");
        }

        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Uploaded file is not a valid readable JPG or PNG image");
            }
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Uploaded file is corrupted or not a valid image");
        }
        return mimeType;
    }

    private boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] bytes) {
        return bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;
    }
}
