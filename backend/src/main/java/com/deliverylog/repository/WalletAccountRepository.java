package com.deliverylog.repository;

import com.deliverylog.entity.WalletAccount;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletAccountRepository extends JpaRepository<WalletAccount, Long> {
    Optional<WalletAccount> findByPartnerId(Long partnerId);
}
