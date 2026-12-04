package com.deliverylog.service;

import com.deliverylog.dto.SupportDtos;
import com.deliverylog.entity.Notification;
import com.deliverylog.entity.Order;
import com.deliverylog.entity.User;
import com.deliverylog.entity.enums.NotificationCategory;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.NotificationRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final RealtimeEventService realtimeEventService;
    private final DeliveryLogMapper mapper;

    public NotificationService(
            NotificationRepository notificationRepository,
            RealtimeEventService realtimeEventService,
            DeliveryLogMapper mapper) {
        this.notificationRepository = notificationRepository;
        this.realtimeEventService = realtimeEventService;
        this.mapper = mapper;
    }

    @Transactional
    public Notification createNotification(
            User user,
            Order order,
            NotificationCategory category,
            String title,
            String message) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setOrder(order);
        notification.setCategory(category);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setIsRead(false);
        Notification saved = notificationRepository.save(notification);
        realtimeEventService.publishToUser(
                user.getId(),
                "NOTIFICATION",
                Map.of("id", saved.getId(), "category", category.name(), "title", title));
        return saved;
    }

    @Transactional(readOnly = true)
    public SupportDtos.PagedNotificationsResponse getNotifications(Long userId, int page, int size) {
        return getFilteredNotifications(userId, null, false, page, size);
    }

    @Transactional(readOnly = true)
    public SupportDtos.PagedNotificationsResponse getFilteredNotifications(
            Long userId, String categoryFilter, boolean unreadOnly, int page, int size) {
        NotificationCategory category = null;
        if (categoryFilter != null && !categoryFilter.isBlank() && !"ALL".equalsIgnoreCase(categoryFilter)) {
            category = NotificationCategory.valueOf(categoryFilter.trim().toUpperCase());
        }
        Page<Notification> result = notificationRepository.searchNotifications(
                userId, category, unreadOnly,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        long unreadCount = notificationRepository.countByUserIdAndIsReadFalse(userId);
        List<SupportDtos.NotificationResponse> items = result.getContent().stream()
                .map(mapper::toNotificationResponse)
                .toList();
        return new SupportDtos.PagedNotificationsResponse(
                items,
                unreadCount,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    @Transactional
    public SupportDtos.NotificationResponse markRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!Boolean.TRUE.equals(notification.getIsRead())) {
            notification.setIsRead(true);
            notification.setReadAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
        }
        return mapper.toNotificationResponse(notification);
    }

    @Transactional
    public int markAllRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndIsReadFalse(userId);
        LocalDateTime now = LocalDateTime.now();
        for (Notification n : unread) {
            n.setIsRead(true);
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
        return unread.size();
    }
}
