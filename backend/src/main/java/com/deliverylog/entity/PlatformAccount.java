package com.deliverylog.entity;

import com.deliverylog.entity.enums.ConnectionStatus;
import com.deliverylog.entity.enums.PlatformName;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "platform_accounts", uniqueConstraints = {
    @UniqueConstraint(name = "uk_partner_platform", columnNames = {"partner_id", "platform_name"})
})
public class PlatformAccount extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private DeliveryPartner partner;

    @Enumerated(EnumType.STRING)
    @Column(name = "platform_name", nullable = false, length = 30)
    private PlatformName platformName;

    @Column(name = "external_account_id", length = 100)
    private String externalAccountId;

    @Column(name = "display_handle", length = 120)
    private String displayHandle;

    @Enumerated(EnumType.STRING)
    @Column(name = "connection_status", nullable = false, length = 25)
    private ConnectionStatus connectionStatus = ConnectionStatus.DISCONNECTED;

    @Column(name = "integration_mode", nullable = false, length = 20)
    private String integrationMode = "DEMO";

    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public DeliveryPartner getPartner() { return partner; }
    public void setPartner(DeliveryPartner partner) { this.partner = partner; }

    public PlatformName getPlatformName() { return platformName; }
    public void setPlatformName(PlatformName platformName) { this.platformName = platformName; }

    public String getExternalAccountId() { return externalAccountId; }
    public void setExternalAccountId(String externalAccountId) { this.externalAccountId = externalAccountId; }

    public String getDisplayHandle() { return displayHandle; }
    public void setDisplayHandle(String displayHandle) { this.displayHandle = displayHandle; }

    public ConnectionStatus getConnectionStatus() { return connectionStatus; }
    public void setConnectionStatus(ConnectionStatus connectionStatus) { this.connectionStatus = connectionStatus; }

    public String getIntegrationMode() { return integrationMode; }
    public void setIntegrationMode(String integrationMode) { this.integrationMode = integrationMode; }

    public LocalDateTime getLastSyncedAt() { return lastSyncedAt; }
    public void setLastSyncedAt(LocalDateTime lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }
}
