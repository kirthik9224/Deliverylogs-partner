package com.deliverylog.repository;

import com.deliverylog.entity.PartnerProfilePhoto;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartnerProfilePhotoRepository extends JpaRepository<PartnerProfilePhoto, Long> {
    Optional<PartnerProfilePhoto> findByPartnerId(Long partnerId);
    void deleteByPartnerId(Long partnerId);
}
