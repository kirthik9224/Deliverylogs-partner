package com.deliverylog.repository;

import com.deliverylog.entity.Shift;
import com.deliverylog.entity.enums.ShiftStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShiftRepository extends JpaRepository<Shift, Long> {
    List<Shift> findByPartnerIdOrderByScheduledStartDesc(Long partnerId);
    Page<Shift> findByPartnerIdOrderByScheduledStartDesc(Long partnerId, Pageable pageable);
    Optional<Shift> findFirstByPartnerIdAndStatusOrderByActualStartDesc(Long partnerId, ShiftStatus status);
    Optional<Shift> findFirstByPartnerIdAndStatusOrderByScheduledStartAsc(Long partnerId, ShiftStatus status);

    @EntityGraph(attributePaths = {"partner", "partner.user"})
    Page<Shift> findAllByOrderByScheduledStartDesc(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"partner", "partner.user"})
    List<Shift> findByStatusAndReminderSentFalseAndScheduledStartBetween(
            ShiftStatus status, LocalDateTime from, LocalDateTime to);

    @Query("""
            SELECT s FROM Shift s
            WHERE s.partner.id = :partnerId
              AND s.status IN :statuses
              AND s.scheduledStart < :scheduledEnd
              AND s.scheduledEnd > :scheduledStart
            """)
    List<Shift> findOverlappingShifts(
            @Param("partnerId") Long partnerId,
            @Param("statuses") Collection<ShiftStatus> statuses,
            @Param("scheduledStart") LocalDateTime scheduledStart,
            @Param("scheduledEnd") LocalDateTime scheduledEnd);
}
