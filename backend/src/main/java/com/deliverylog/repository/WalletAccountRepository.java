package com.deliverylog.repository;

import com.deliverylog.entity.WalletAccount;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WalletAccountRepository extends JpaRepository<WalletAccount, Long> {
    Optional<WalletAccount> findByPartnerId(Long partnerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WalletAccount w where w.partner.id = :partnerId")
    Optional<WalletAccount> findByPartnerIdForUpdate(@Param("partnerId") Long partnerId);
}
