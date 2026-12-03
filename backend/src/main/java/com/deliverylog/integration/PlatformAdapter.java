package com.deliverylog.integration;

import com.deliverylog.entity.enums.PlatformName;

public interface PlatformAdapter {

    PlatformName platform();

    String displayName();

    boolean isLiveConfigured();

    PlatformSyncResult connect(String partnerCode, String requestedHandle);

    PlatformSyncResult sync(String externalAccountId);
}
