package com.deliverylog.integration;

import com.deliverylog.entity.enums.PlatformName;
import com.deliverylog.exception.ResourceNotFoundException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PlatformIntegrationRegistry {

    private final Map<PlatformName, PlatformAdapter> adapters = new EnumMap<>(PlatformName.class);

    public PlatformIntegrationRegistry(List<PlatformAdapter> adapterList) {
        for (PlatformAdapter adapter : adapterList) {
            adapters.put(adapter.platform(), adapter);
        }
    }

    public PlatformAdapter getAdapter(PlatformName platform) {
        PlatformAdapter adapter = adapters.get(platform);
        if (adapter == null) {
            throw new ResourceNotFoundException("No integration adapter found for platform: " + platform);
        }
        return adapter;
    }
}
