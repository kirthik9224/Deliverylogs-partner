package com.deliverylog.integration;

import com.deliverylog.config.AppProperties;
import com.deliverylog.entity.enums.PlatformName;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

@Component
public class ZomatoMockAdapter implements PlatformAdapter {

    private final AppProperties appProperties;

    public ZomatoMockAdapter(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public PlatformName platform() {
        return PlatformName.ZOMATO;
    }

    @Override
    public String displayName() {
        return "Zomato Delivery Partner";
    }

    @Override
    public boolean isLiveConfigured() {
        String key = appProperties.getIntegrations().getZomatoApiKey();
        return "live".equalsIgnoreCase(appProperties.getIntegrations().getMode())
                && key != null && !key.isBlank();
    }

    @Override
    public PlatformSyncResult connect(String partnerCode, String requestedHandle) {
        String handle = (requestedHandle != null && !requestedHandle.isBlank())
                ? requestedHandle.trim()
                : "zmt-" + partnerCode.toLowerCase();
        String mode = isLiveConfigured() ? "LIVE" : "DEMO";
        String notice = isLiveConfigured()
                ? "Connected via configured Zomato partner API."
                : "Demo Adapter: Simulated Zomato connection (no real third-party OAuth or credentials used).";
        return new PlatformSyncResult("ZMT-" + partnerCode, handle, mode, LocalDateTime.now(), notice);
    }

    @Override
    public PlatformSyncResult sync(String externalAccountId) {
        String mode = isLiveConfigured() ? "LIVE" : "DEMO";
        String notice = isLiveConfigured()
                ? "Synced with Zomato partner API."
                : "Demo Adapter: Synchronized sample Zomato feed.";
        return new PlatformSyncResult(externalAccountId, null, mode, LocalDateTime.now(), notice);
    }
}
