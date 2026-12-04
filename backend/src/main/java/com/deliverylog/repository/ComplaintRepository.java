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
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    @EntityGraph(attributePaths = {"problem", "order"})
    List<Complaint> findByPartnerIdOrderByCreatedAtDesc(Long partnerId);

    @EntityGraph(attributePaths = {"problem", "order"})
    @Query("""
            SELECT c FROM Complaint c
            WHERE c.partner.id = :partnerId
              AND (:stage IS NULL OR c.workflowStage = :stage)
              AND (:category IS NULL OR LOWER(c.category) = :category)
            ORDER BY c.createdAt DESC
            """)
    Page<Complaint> searchPartnerComplaints(
            @Param("partnerId") Long partnerId,
            @Param("stage") ComplaintStage stage,
            @Param("category") String category,
            Pageable pageable);

    @EntityGraph(attributePaths = {"problem", "order"})
    Optional<Complaint> findByIdAndPartnerId(Long id, Long partnerId);

    @EntityGraph(attributePaths = {"problem", "order", "partner", "partner.user"})
    List<Complaint> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"problem", "order", "partner", "partner.user"})
    Page<Complaint> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"problem", "order", "partner", "partner.user"})
    @Query("""
            SELECT c FROM Complaint c
            WHERE (:stage IS NULL OR c.workflowStage = :stage)
              AND (:category IS NULL OR LOWER(c.category) = :category)
            ORDER BY c.createdAt DESC
            """)
    Page<Complaint> searchAdminComplaints(
            @Param("stage") ComplaintStage stage,
            @Param("category") String category,
            Pageable pageable);

    @EntityGraph(attributePaths = {"problem", "order", "partner", "partner.user"})
    Optional<Complaint> findWithDetailsById(Long id);

    long countByPartnerIdAndWorkflowStageIn(Long partnerId, Collection<ComplaintStage> stages);
    long countByWorkflowStageIn(Collection<ComplaintStage> stages);
}
