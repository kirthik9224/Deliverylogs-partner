package com.deliverylog.service;

import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.User;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.repository.UserRepository;
import com.deliverylog.security.UserPrincipal;
import org.springframework.stereotype.Service;

@Service
public class PartnerLookupService {

    private final UserRepository userRepository;
    private final DeliveryPartnerRepository partnerRepository;

    public PartnerLookupService(UserRepository userRepository, DeliveryPartnerRepository partnerRepository) {
        this.userRepository = userRepository;
        this.partnerRepository = partnerRepository;
    }

    public User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
    }

    public DeliveryPartner getPartner(UserPrincipal principal) {
        return partnerRepository.findByUserId(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Delivery partner profile not found"));
    }
}
