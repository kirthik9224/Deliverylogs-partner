package com.deliverylog.repository;

import com.deliverylog.entity.ComplaintMessage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintMessageRepository extends JpaRepository<ComplaintMessage, Long> {
    List<ComplaintMessage> findByComplaintIdOrderBySentAtAsc(Long complaintId);
}
