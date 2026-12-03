package com.deliverylog.repository;

import com.deliverylog.entity.RejectionReason;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RejectionReasonRepository extends JpaRepository<RejectionReason, Long> {
    List<RejectionReason> findByActiveTrueOrderBySortOrderAsc();
}
