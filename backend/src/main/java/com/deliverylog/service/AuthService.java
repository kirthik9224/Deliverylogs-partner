package com.deliverylog.service;

import com.deliverylog.config.AppProperties;
import com.deliverylog.dto.AuthDtos;
import com.deliverylog.entity.*;
import com.deliverylog.entity.enums.*;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ConflictException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.*;
import com.deliverylog.security.CustomUserDetailsService;
import com.deliverylog.security.JwtService;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.util.InputValidationUtil;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final PlatformAccountRepository platformAccountRepository;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final DeliveryLogMapper mapper;
    private final AppProperties appProperties;

    public AuthService(
            UserRepository userRepository,
            DeliveryPartnerRepository partnerRepository,
            PlatformAccountRepository platformAccountRepository,
            NotificationService notificationService,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            CustomUserDetailsService userDetailsService,
            DeliveryLogMapper mapper,
            AppProperties appProperties) {
        this.userRepository = userRepository;
        this.partnerRepository = partnerRepository;
        this.platformAccountRepository = platformAccountRepository;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.mapper = mapper;
        this.appProperties = appProperties;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        String mobile = InputValidationUtil.normalizeAndValidatePhone(request.mobileNumber());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        if (userRepository.existsByMobileNumber(mobile)) {
            throw new ConflictException("An account with this mobile number already exists");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setMobileNumber(mobile);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.PARTNER);
        user.setActive(true);
        user = userRepository.save(user);

        DeliveryPartner partner = new DeliveryPartner();
        partner.setUser(user);
        partner.setPartnerCode("DL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        partner.setVehicleType(request.vehicleType().trim());
        partner.setVehicleNumber(request.vehicleNumber().trim().toUpperCase());
        partner.setLicenseNumber(request.licenseNumber() != null ? request.licenseNumber().trim() : null);
        partner.setCity(request.city() != null && !request.city().isBlank() ? request.city().trim() : "Bengaluru");
        partner.setDeliveryZone(request.deliveryZone() != null && !request.deliveryZone().isBlank()
                ? request.deliveryZone().trim() : "Central Zone");
        partner.setAvailabilityStatus(AvailabilityStatus.ONLINE);
        partner = partnerRepository.save(partner);

        for (PlatformName platform : PlatformName.values()) {
            PlatformAccount account = new PlatformAccount();
            account.setPartner(partner);
            account.setPlatformName(platform);
            account.setConnectionStatus(ConnectionStatus.DISCONNECTED);
            account.setIntegrationMode("DEMO");
            platformAccountRepository.save(account);
        }

        notificationService.createNotification(
                user,
                null,
                NotificationCategory.SHIFT,
                "Welcome to DeliveryLog",
                "Your delivery partner profile (" + partner.getPartnerCode() + ") is active. Link your delivery platforms to begin tracking orders.");

        UserPrincipal principal = new UserPrincipal(user);
        return buildAuthResponse(principal, partner, false);
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String identifier = request.identifier().trim();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(identifier, request.password()));

        UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserByUsername(identifier);
        DeliveryPartner partner = partnerRepository.findByUserId(principal.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Partner profile not found"));

        log.info("Partner {} logged in", partner.getPartnerCode());
        return buildAuthResponse(principal, partner, request.rememberMe());
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request) {
        String token = request.refreshToken();
        if (!jwtService.isValid(token, "refresh")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
        }
        String subject = jwtService.extractSubject(token);
        UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserByUsername(subject);
        DeliveryPartner partner = partnerRepository.findByUserId(principal.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Partner profile not found"));

        return buildAuthResponse(principal, partner, false);
    }

    public AuthDtos.MessageResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        String identifier = request.identifier().trim();
        boolean exists = userRepository.findByEmailIgnoreCase(identifier).isPresent()
                || userRepository.findByMobileNumber(identifier).isPresent();
        log.info("Password reset requested for identifier (accountExists={})", exists);
        return new AuthDtos.MessageResponse(
                "If a DeliveryLog account matches that email or mobile number, password reset instructions have been queued.");
    }

    private AuthDtos.AuthResponse buildAuthResponse(
            UserPrincipal principal, DeliveryPartner partner, boolean rememberMe) {
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.generateRefreshToken(principal, rememberMe);
        return new AuthDtos.AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                appProperties.getJwt().getAccessExpirationMs(),
                mapper.toProfileResponse(partner));
    }
}
