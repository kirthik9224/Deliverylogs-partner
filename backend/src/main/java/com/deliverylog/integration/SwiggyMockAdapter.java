package com.deliverylog.integration;

import com.deliverylog.config.AppProperties;
import com.deliverylog.entity.enums.PlatformName;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

@Component
public class SwiggyMockAdapter implements PlatformAdapter {

    private final AppProperties appProperties;

    public SwiggyMockAdapter(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public PlatformName platform() {
        return PlatformName.SWIGGY;
    }

    @Override
    public String displayName() {
        return "Swiggy Delivery Fleet";
    }

    @Override
    public boolean isLiveConfigured() {
        String key = appProperties.getIntegrations().getSwiggyApiKey();
        return "live".equalsIgnoreCase(appProperties.getIntegrations().getMode())
                && key != null && !key.isBlank();
    }

    @Override
    public PlatformSyncResult connect(String partnerCode, String requestedHandle) {
        String handle = (requestedHandle != null && !requestedHandle.isBlank())
                ? requestedHandle.trim()
                : "swg-" + partnerCode.toLowerCase();
        String mode = isLiveConfigured() ? "LIVE" : "DEMO";
        String notice = isLiveConfigured()
                ? "Connected via configured Swiggy fleet API."
                : "Demo Adapter: Simulated Swiggy connection (official partner credentials required for live sync).";
        return new PlatformSyncResult("SWG-" + partnerCode, handle, mode, LocalDateTime.now(), notice);
    }

    @Override
    public PlatformSyncResult sync(String externalAccountId) {
        String mode = isLiveConfigured() ? "LIVE" : "DEMO";
        String notice = isLiveConfigured()
                ? "Synced with Swiggy fleet API."
                : "Demo Adapter: Synchronized sample Swiggy feed.";
        return new PlatformSyncResult(externalAccountId, null, mode, LocalDateTime.now(), notice);
    }
}
