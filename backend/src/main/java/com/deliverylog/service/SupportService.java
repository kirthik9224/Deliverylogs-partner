package com.deliverylog.service;

import com.deliverylog.dto.SupportDtos;
import com.deliverylog.entity.SupportTicket;
import com.deliverylog.entity.User;
import com.deliverylog.entity.enums.NotificationCategory;
import com.deliverylog.entity.enums.TicketPriority;
import com.deliverylog.entity.enums.TicketStatus;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.SupportTicketRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupportService {

    private final SupportTicketRepository ticketRepository;
    private final NotificationService notificationService;
    private final DeliveryLogMapper mapper;

    public SupportService(
            SupportTicketRepository ticketRepository,
            NotificationService notificationService,
            DeliveryLogMapper mapper) {
        this.ticketRepository = ticketRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<SupportDtos.SupportTicketResponse> getTickets(Long userId) {
        return getTickets(userId, 0, 50);
    }

    @Transactional(readOnly = true)
    public List<SupportDtos.SupportTicketResponse> getTickets(Long userId, int page, int size) {
        return ticketRepository.findByUserIdOrderByCreatedAtDesc(
                        userId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)))
                .getContent().stream()
                .map(mapper::toSupportTicketResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SupportDtos.SupportTicketResponse> getAllTickets() {
        return getAllTickets(0, 50);
    }

    @Transactional(readOnly = true)
    public List<SupportDtos.SupportTicketResponse> getAllTickets(int page, int size) {
        return ticketRepository.findAllByOrderByCreatedAtDesc(
                        PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)))
                .getContent().stream()
                .map(mapper::toSupportTicketResponse)
                .toList();
    }

    @Transactional
    public SupportDtos.SupportTicketResponse updateTicketStatus(
            Long ticketId, SupportDtos.UpdateTicketStatusRequest request) {
        SupportTicket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Support ticket not found"));
        TicketStatus current = ticket.getStatus();
        TicketStatus target = request.status();
        if (current == TicketStatus.CLOSED && target != TicketStatus.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Closed support tickets cannot be reopened");
        }
        ticket.setStatus(target);
        if (request.resolutionNotes() != null && !request.resolutionNotes().isBlank()) {
            ticket.setResolutionNotes(request.resolutionNotes().trim());
        }
        ticket = ticketRepository.save(ticket);

        notificationService.createNotification(
                ticket.getUser(),
                null,
                NotificationCategory.DELIVERY_UPDATE,
                "Support Ticket Updated: " + ticket.getTicketNumber(),
                "Status changed to " + target.name() + (ticket.getResolutionNotes() != null
                        ? " — " + ticket.getResolutionNotes() : ""));

        return mapper.toSupportTicketResponse(ticket);
    }

    @Transactional
    public SupportDtos.SupportTicketResponse createTicket(User user, SupportDtos.CreateTicketRequest request) {
        SupportTicket ticket = new SupportTicket();
        ticket.setUser(user);
        ticket.setTicketNumber("TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        ticket.setCategory(request.category().trim());
        ticket.setSubject(request.subject().trim());
        ticket.setDescription(request.description().trim());
        ticket.setPriority(request.priority() != null ? request.priority() : TicketPriority.MEDIUM);
        ticket.setStatus(TicketStatus.OPEN);
        ticket = ticketRepository.save(ticket);

        notificationService.createNotification(
                user,
                null,
                NotificationCategory.DELIVERY_UPDATE,
                "Support Ticket Created: " + ticket.getTicketNumber(),
                "Our partner support team has received your ticket: " + ticket.getSubject());

        return mapper.toSupportTicketResponse(ticket);
    }

    public List<SupportDtos.FaqItem> getFaqs() {
        return List.of(
                new SupportDtos.FaqItem(
                        "faq-1", "Orders",
                        "How do I accept or reject a new delivery assignment?",
                        "Open Assignments from the dashboard or bottom bar, inspect pickup/drop-off distance and payout, then tap Accept to begin tracking or Reject with a valid reason."),
                new SupportDtos.FaqItem(
                        "faq-2", "Tracking",
                        "Why does Order Tracking show Demo Mode?",
                        "Demo Mode displays simulated route coordinates until live GPS permissions are granted or a commercial map/tracking key is configured in production."),
                new SupportDtos.FaqItem(
                        "faq-3", "Earnings & Payouts",
                        "When are delivery earnings credited to My Earnings?",
                        "Per-order base fees, distance incentives, and item bonuses are recorded immediately upon delivery completion and included in your weekly payout cycle."),
                new SupportDtos.FaqItem(
                        "faq-4", "Account Linking",
                        "How do Zomato, Swiggy, and Amazon connections work?",
                        "DeliveryLog uses modular platform integration adapters. In local/demo environments, connections run through Demo Adapters without accessing real third-party credentials."),
                new SupportDtos.FaqItem(
                        "faq-5", "Shifts",
                        "How do shifts affect my online availability?",
                        "Starting a shift automatically switches your partner availability to ONLINE; ending a shift logs your working minutes and moves you to OFFLINE.")
        );
    }
}
