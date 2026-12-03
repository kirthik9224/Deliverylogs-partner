package com.deliverylog.repository;

import com.deliverylog.entity.Shift;
import com.deliverylog.entity.enums.ShiftStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftRepository extends JpaRepository<Shift, Long> {
    List<Shift> findByPartnerIdOrderByScheduledStartDesc(Long partnerId);
    Optional<Shift> findFirstByPartnerIdAndStatusOrderByActualStartDesc(Long partnerId, ShiftStatus status);
}
