package com.deliverylog.repository;

import com.deliverylog.entity.PlatformAccount;
import com.deliverylog.entity.enums.PlatformName;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformAccountRepository extends JpaRepository<PlatformAccount, Long> {
    List<PlatformAccount> findByPartnerIdOrderByPlatformNameAsc(Long partnerId);
    Optional<PlatformAccount> findByPartnerIdAndPlatformName(Long partnerId, PlatformName platformName);
    Optional<PlatformAccount> findByIdAndPartnerId(Long id, Long partnerId);
}
