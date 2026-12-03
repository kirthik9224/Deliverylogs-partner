package com.deliverylog.integration;

import java.time.LocalDateTime;

public record PlatformSyncResult(
    String externalAccountId,
    String displayHandle,
    String integrationMode,
    LocalDateTime syncedAt,
    String notice
) {}
