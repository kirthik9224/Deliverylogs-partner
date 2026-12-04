package com.deliverylog.repository;

import com.deliverylog.entity.Complaint;
import com.deliverylog.entity.enums.ComplaintStage;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    @EntityGraph(attributePaths = {"problem", "order"})
    List<Complaint> findByPartnerIdOrderByCreatedAtDesc(Long partnerId);

    @EntityGraph(attributePaths = {"problem", "order"})
    Optional<Complaint> findByIdAndPartnerId(Long id, Long partnerId);

    @EntityGraph(attributePaths = {"problem", "order", "partner", "partner.user"})
    List<Complaint> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"problem", "order", "partner", "partner.user"})
    Page<Complaint> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"problem", "order", "partner", "partner.user"})
    Optional<Complaint> findWithDetailsById(Long id);

    long countByPartnerIdAndWorkflowStageIn(Long partnerId, Collection<ComplaintStage> stages);
    long countByWorkflowStageIn(Collection<ComplaintStage> stages);
}
