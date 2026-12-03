package com.deliverylog.entity;

import com.deliverylog.entity.enums.AvailabilityStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "delivery_partners")
public class DeliveryPartner extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "partner_code", nullable = false, unique = true, length = 32)
    private String partnerCode;

    @Column(name = "vehicle_type", nullable = false, length = 40)
    private String vehicleType = "Motorcycle";

    @Column(name = "vehicle_number", nullable = false, length = 40)
    private String vehicleNumber;

    @Column(name = "license_number", length = 60)
    private String licenseNumber;

    @Column(nullable = false, length = 80)
    private String city = "Bengaluru";

    @Column(name = "delivery_zone", nullable = false, length = 80)
    private String deliveryZone = "Central Zone";

    @Enumerated(EnumType.STRING)
    @Column(name = "availability_status", nullable = false, length = 20)
    private AvailabilityStatus availabilityStatus = AvailabilityStatus.ONLINE;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal rating = new BigDecimal("4.85");

    @Column(name = "total_completed_deliveries", nullable = false)
    private Integer totalCompletedDeliveries = 0;

    @Column(name = "profile_photo_url", length = 512)
    private String profilePhotoUrl;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getPartnerCode() { return partnerCode; }
    public void setPartnerCode(String partnerCode) { this.partnerCode = partnerCode; }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }

    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getDeliveryZone() { return deliveryZone; }
    public void setDeliveryZone(String deliveryZone) { this.deliveryZone = deliveryZone; }

    public AvailabilityStatus getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(AvailabilityStatus availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public BigDecimal getRating() { return rating; }
    public void setRating(BigDecimal rating) { this.rating = rating; }

    public Integer getTotalCompletedDeliveries() { return totalCompletedDeliveries; }
    public void setTotalCompletedDeliveries(Integer totalCompletedDeliveries) { this.totalCompletedDeliveries = totalCompletedDeliveries; }

    public String getProfilePhotoUrl() { return profilePhotoUrl; }
    public void setProfilePhotoUrl(String profilePhotoUrl) { this.profilePhotoUrl = profilePhotoUrl; }
}
