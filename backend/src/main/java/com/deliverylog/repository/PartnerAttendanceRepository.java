package com.deliverylog.repository;

import com.deliverylog.entity.PartnerAttendance;
import com.deliverylog.entity.enums.AdherenceStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartnerAttendanceRepository extends JpaRepository<PartnerAttendance, Long> {

    Page<PartnerAttendance> findByPartnerIdAndAttendanceDateBetweenOrderByAttendanceDateDescCheckInAtDesc(
            Long partnerId, LocalDate fromDate, LocalDate toDate, Pageable pageable);

    List<PartnerAttendance> findByPartnerIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
            Long partnerId, LocalDate fromDate, LocalDate toDate);

    Optional<PartnerAttendance> findFirstByPartnerIdAndAttendanceDateAndCheckOutAtIsNullOrderByCheckInAtDesc(
            Long partnerId, LocalDate attendanceDate);

    @EntityGraph(attributePaths = {"partner", "partner.user", "shift"})
    Page<PartnerAttendance> findAllByOrderByAttendanceDateDescCheckInAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"partner", "partner.user", "shift"})
    @Query("""
            SELECT a FROM PartnerAttendance a
            WHERE (:adherence IS NULL OR a.adherenceStatus = :adherence)
              AND (:qPattern IS NULL
                   OR LOWER(a.partner.partnerCode) LIKE :qPattern
                   OR LOWER(a.partner.user.fullName) LIKE :qPattern)
            ORDER BY a.attendanceDate DESC, a.checkInAt DESC
            """)
    Page<PartnerAttendance> searchAdminAttendance(
            @Param("adherence") AdherenceStatus adherence,
            @Param("qPattern") String qPattern,
            Pageable pageable);
}
