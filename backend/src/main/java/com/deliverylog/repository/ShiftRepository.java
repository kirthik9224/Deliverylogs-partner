package com.deliverylog.repository;

import com.deliverylog.entity.Shift;
import com.deliverylog.entity.enums.ShiftStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShiftRepository extends JpaRepository<Shift, Long> {
    List<Shift> findByPartnerIdOrderByScheduledStartDesc(Long partnerId);
    Optional<Shift> findFirstByPartnerIdAndStatusOrderByActualStartDesc(Long partnerId, ShiftStatus status);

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
