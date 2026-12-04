package com.deliverylog.repository;

import com.deliverylog.entity.Notification;
import com.deliverylog.entity.enums.NotificationCategory;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @Query("""
            SELECT n FROM Notification n
            WHERE n.user.id = :userId
              AND (:category IS NULL OR n.category = :category)
              AND (:unreadOnly = false OR n.isRead = false)
            ORDER BY n.createdAt DESC
            """)
    Page<Notification> searchNotifications(
            @Param("userId") Long userId,
            @Param("category") NotificationCategory category,
            @Param("unreadOnly") boolean unreadOnly,
            Pageable pageable);

    java.util.List<Notification> findByUserIdAndIsReadFalse(Long userId);
    long countByUserIdAndIsReadFalse(Long userId);
    Optional<Notification> findByIdAndUserId(Long id, Long userId);
}
