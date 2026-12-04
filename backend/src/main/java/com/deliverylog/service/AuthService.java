package com.deliverylog.service;

import com.deliverylog.config.AppProperties;
import com.deliverylog.dto.AuthDtos;
import com.deliverylog.entity.*;
import com.deliverylog.entity.enums.*;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ConflictException;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.*;
import com.deliverylog.security.CustomUserDetailsService;
import com.deliverylog.security.JwtService;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.util.InputValidationUtil;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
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
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final PlatformAccountRepository platformAccountRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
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
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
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
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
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
        InputValidationUtil.validateStrongPassword(request.password());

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

    @Transactional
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

    @Transactional
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request) {
        String token = request.refreshToken();
        if (!jwtService.isValid(token, "refresh")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
        }
        String tokenHash = InputValidationUtil.sha256Hex(token);
        RefreshToken persisted = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Refresh session is invalid or revoked"));
        if (Boolean.TRUE.equals(persisted.getRevoked()) || persisted.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token has expired or been revoked");
        }

        persisted.setRevoked(true);
        refreshTokenRepository.save(persisted);

        String subject = jwtService.extractSubject(token);
        UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserByUsername(subject);
        DeliveryPartner partner = partnerRepository.findByUserId(principal.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Partner profile not found"));

        return buildAuthResponse(principal, partner, false);
    }

    @Transactional
    public AuthDtos.MessageResponse logout(AuthDtos.LogoutRequest request) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            String tokenHash = InputValidationUtil.sha256Hex(request.refreshToken().trim());
            refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(rt -> {
                rt.setRevoked(true);
                refreshTokenRepository.save(rt);
            });
        }
        return new AuthDtos.MessageResponse("Logged out successfully");
    }

    @Transactional
    public AuthDtos.MessageResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        String identifier = request.identifier().trim();
        Optional<User> matched = userRepository.findByEmailIgnoreCase(identifier)
                .or(() -> userRepository.findByMobileNumber(identifier));
        matched.ifPresent(user -> issueResetTokenInternal(user));
        log.info("Password reset requested (accountMatched={})", matched.isPresent());
        return new AuthDtos.MessageResponse(
                "If a DeliveryLog account matches that email or mobile number, password reset instructions have been queued.");
    }

    @Transactional
    public AuthDtos.AdminResetTokenResponse adminIssuePasswordResetToken(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
        IssuedToken issued = issueResetTokenInternal(user);
        return new AuthDtos.AdminResetTokenResponse(
                issued.rawToken(),
                issued.expiresAt(),
                "Single-use password reset token generated (valid for 15 minutes).");
    }

    @Transactional
    public AuthDtos.MessageResponse resetPassword(AuthDtos.ResetPasswordRequest request) {
        InputValidationUtil.validateStrongPassword(request.newPassword());
        String tokenHash = InputValidationUtil.sha256Hex(request.token().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid password reset token"));

        if (Boolean.TRUE.equals(resetToken.getUsed()) || resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password reset token has expired or already been used");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        revokeAllRefreshTokensForUser(user.getId());
        return new AuthDtos.MessageResponse("Password reset successfully. Please sign in with your new password.");
    }

    private IssuedToken issueResetTokenInternal(User user) {
        List<PasswordResetToken> previous = passwordResetTokenRepository.findByUserIdAndUsedFalse(user.getId());
        for (PasswordResetToken old : previous) {
            old.setUsed(true);
        }
        passwordResetTokenRepository.saveAll(previous);

        byte[] rawBytes = new byte[32];
        SECURE_RANDOM.nextBytes(rawBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(15);

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(InputValidationUtil.sha256Hex(rawToken));
        token.setUsed(false);
        token.setExpiresAt(expiresAt);
        passwordResetTokenRepository.save(token);
        return new IssuedToken(rawToken, expiresAt);
    }

    private void revokeAllRefreshTokensForUser(Long userId) {
        List<RefreshToken> active = refreshTokenRepository.findByUserIdAndRevokedFalse(userId);
        for (RefreshToken rt : active) {
            rt.setRevoked(true);
        }
        refreshTokenRepository.saveAll(active);
    }

    private AuthDtos.AuthResponse buildAuthResponse(
            UserPrincipal principal, DeliveryPartner partner, boolean rememberMe) {
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.generateRefreshToken(principal, rememberMe);

        long refreshMs = rememberMe
                ? appProperties.getJwt().getRefreshExpirationMs() * 4
                : appProperties.getJwt().getRefreshExpirationMs();
        RefreshToken rt = new RefreshToken();
        rt.setUser(partner.getUser());
        rt.setTokenHash(InputValidationUtil.sha256Hex(refreshToken));
        rt.setRevoked(false);
        rt.setExpiresAt(LocalDateTime.now().plus(refreshMs, ChronoUnit.MILLIS));
        refreshTokenRepository.save(rt);

        return new AuthDtos.AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                appProperties.getJwt().getAccessExpirationMs(),
                mapper.toProfileResponse(partner));
    }

    private record IssuedToken(String rawToken, LocalDateTime expiresAt) {}
}
