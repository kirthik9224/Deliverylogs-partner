package com.deliverylog.service;

import com.deliverylog.dto.V2Dtos;
import com.deliverylog.entity.AdminAuditLog;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.PartnerActivityLog;
import com.deliverylog.entity.User;
import com.deliverylog.repository.AdminAuditLogRepository;
import com.deliverylog.repository.PartnerActivityLogRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records partner operational timeline entries and immutable admin audit logs. */
@Service
public class ActivityLogService {

    private final PartnerActivityLogRepository activityRepository;
    private final AdminAuditLogRepository auditRepository;

    public ActivityLogService(
            PartnerActivityLogRepository activityRepository,
            AdminAuditLogRepository auditRepository) {
        this.activityRepository = activityRepository;
        this.auditRepository = auditRepository;
    }

    @Transactional
    public void recordPartnerActivity(
            DeliveryPartner partner,
            String activityType,
            Long referenceId,
            String title,
            String description) {
        if (partner == null) {
            return;
        }
        PartnerActivityLog entry = new PartnerActivityLog();
        entry.setPartner(partner);
        entry.setActivityType(activityType);
        entry.setReferenceId(referenceId);
        entry.setTitle(title);
        entry.setDescription(description);
        entry.setOccurredAt(LocalDateTime.now());
        activityRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public V2Dtos.PagedActivityResponse getPartnerActivity(Long partnerId, int page, int size) {
        Page<PartnerActivityLog> result = activityRepository.findByPartnerIdOrderByOccurredAtDesc(
                partnerId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        List<V2Dtos.ActivityLogItem> items = result.getContent().stream()
                .map(a -> new V2Dtos.ActivityLogItem(
                        a.getId(), a.getActivityType(), a.getReferenceId(), a.getTitle(), a.getDescription(), a.getOccurredAt()))
                .toList();
        return new V2Dtos.PagedActivityResponse(
                items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public void recordAdminAudit(
            User actor,
            String actionType,
            String targetEntity,
            Long targetId,
            String summary) {
        if (actor == null) {
            return;
        }
        AdminAuditLog log = new AdminAuditLog();
        log.setActorUser(actor);
        log.setActionType(actionType);
        log.setTargetEntity(targetEntity);
        log.setTargetId(targetId);
        log.setSummary(summary);
        log.setRequestId(MDC.get("requestId"));
        auditRepository.save(log);
    }

    @Transactional(readOnly = true)
    public V2Dtos.PagedAuditLogsResponse getAdminAuditLogs(int page, int size) {
        Page<AdminAuditLog> result = auditRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        List<V2Dtos.AdminAuditLogResponse> items = result.getContent().stream()
                .map(l -> new V2Dtos.AdminAuditLogResponse(
                        l.getId(),
                        l.getActorUser().getEmail(),
                        l.getActorUser().getFullName(),
                        l.getActionType(),
                        l.getTargetEntity(),
                        l.getTargetId(),
                        l.getSummary(),
                        l.getRequestId(),
                        l.getCreatedAt()))
                .toList();
        return new V2Dtos.PagedAuditLogsResponse(
                items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
}
