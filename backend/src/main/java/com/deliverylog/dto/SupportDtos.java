package com.deliverylog.dto;

import com.deliverylog.entity.enums.NotificationCategory;
import com.deliverylog.entity.enums.TicketPriority;
import com.deliverylog.entity.enums.TicketStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

public final class SupportDtos {

    private SupportDtos() {}

    public record NotificationResponse(
        Long id,
        Long orderId,
        NotificationCategory category,
        String title,
        String message,
        Boolean isRead,
        LocalDateTime readAt,
        LocalDateTime createdAt
    ) {}

    public record PagedNotificationsResponse(
        List<NotificationResponse> content,
        long unreadCount,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record CreateTicketRequest(
        @NotBlank(message = "Category is required") String category,
        @NotBlank(message = "Subject is required") String subject,
        @NotBlank(message = "Description is required") String description,
        TicketPriority priority
    ) {}

    public record UpdateTicketStatusRequest(
        @NotNull(message = "Ticket status is required") TicketStatus status,
        String resolutionNotes
    ) {}

    public record SupportTicketResponse(
        Long id,
        String ticketNumber,
        String category,
        String subject,
        String description,
        TicketPriority priority,
        TicketStatus status,
        String resolutionNotes,
        LocalDateTime createdAt
    ) {}

    public record FaqItem(
        String id,
        String category,
        String question,
        String answer
    ) {}
}
