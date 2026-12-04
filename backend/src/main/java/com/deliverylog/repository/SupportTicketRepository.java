package com.deliverylog.repository;

import com.deliverylog.entity.SupportTicket;
import com.deliverylog.entity.enums.TicketStatus;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {
    List<SupportTicket> findByUserIdOrderByCreatedAtDesc(Long userId);
    Page<SupportTicket> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    List<SupportTicket> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "user")
    Page<SupportTicket> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatusIn(Collection<TicketStatus> statuses);
}
