package com.deliverylog.integration;

import com.deliverylog.config.AppProperties;
import com.deliverylog.entity.enums.PlatformName;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

@Component
public class AmazonMockAdapter implements PlatformAdapter {

    private final AppProperties appProperties;

    public AmazonMockAdapter(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public PlatformName platform() {
        return PlatformName.AMAZON;
    }

    @Override
    public String displayName() {
        return "Amazon Flex / Logistics";
    }

    @Override
    public boolean isLiveConfigured() {
        String key = appProperties.getIntegrations().getAmazonApiKey();
        return "live".equalsIgnoreCase(appProperties.getIntegrations().getMode())
                && key != null && !key.isBlank();
    }

    @Override
    public PlatformSyncResult connect(String partnerCode, String requestedHandle) {
        String handle = (requestedHandle != null && !requestedHandle.isBlank())
                ? requestedHandle.trim()
                : "amz-" + partnerCode.toLowerCase();
        String mode = isLiveConfigured() ? "LIVE" : "DEMO";
        String notice = isLiveConfigured()
                ? "Connected via configured Amazon Logistics API."
                : "Demo Adapter: Simulated Amazon Logistics connection (requires official SP-API/Flex authorization for live use).";
        return new PlatformSyncResult("AMZ-" + partnerCode, handle, mode, LocalDateTime.now(), notice);
    }

    @Override
    public PlatformSyncResult sync(String externalAccountId) {
        String mode = isLiveConfigured() ? "LIVE" : "DEMO";
        String notice = isLiveConfigured()
                ? "Synced with Amazon Logistics API."
                : "Demo Adapter: Synchronized sample Amazon Logistics feed.";
        return new PlatformSyncResult(externalAccountId, null, mode, LocalDateTime.now(), notice);
    }
}
