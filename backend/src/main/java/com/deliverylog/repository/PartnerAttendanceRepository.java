package com.deliverylog.repository;

import com.deliverylog.entity.PartnerAttendance;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartnerAttendanceRepository extends JpaRepository<PartnerAttendance, Long> {

    Page<PartnerAttendance> findByPartnerIdAndAttendanceDateBetweenOrderByAttendanceDateDescCheckInAtDesc(
            Long partnerId, LocalDate fromDate, LocalDate toDate, Pageable pageable);

    List<PartnerAttendance> findByPartnerIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
            Long partnerId, LocalDate fromDate, LocalDate toDate);

    Optional<PartnerAttendance> findFirstByPartnerIdAndAttendanceDateAndCheckOutAtIsNullOrderByCheckInAtDesc(
            Long partnerId, LocalDate attendanceDate);

    @EntityGraph(attributePaths = {"partner", "partner.user", "shift"})
    Page<PartnerAttendance> findAllByOrderByAttendanceDateDescCheckInAtDesc(Pageable pageable);
}
