package com.deliverylog.service;

import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.PlatformAccount;
import com.deliverylog.entity.enums.ConnectionStatus;
import com.deliverylog.entity.enums.PlatformName;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.integration.PlatformAdapter;
import com.deliverylog.integration.PlatformIntegrationRegistry;
import com.deliverylog.integration.PlatformSyncResult;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.PlatformAccountRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlatformAccountService {

    private final PlatformAccountRepository accountRepository;
    private final PlatformIntegrationRegistry registry;
    private final DeliveryLogMapper mapper;

    public PlatformAccountService(
            PlatformAccountRepository accountRepository,
            PlatformIntegrationRegistry registry,
            DeliveryLogMapper mapper) {
        this.accountRepository = accountRepository;
        this.registry = registry;
        this.mapper = mapper;
    }

    @Transactional
    public List<PartnerDtos.PlatformAccountResponse> getAccounts(DeliveryPartner partner) {
        ensurePlatformRowsExist(partner);
        return accountRepository.findByPartnerIdOrderByPlatformNameAsc(partner.getId()).stream()
                .map(acc -> mapper.toPlatformAccountResponse(acc, registry.getAdapter(acc.getPlatformName())))
                .toList();
    }

    @Transactional
    public PartnerDtos.PlatformAccountResponse connectAccount(
            DeliveryPartner partner, PartnerDtos.ConnectAccountRequest request) {
        ensurePlatformRowsExist(partner);
        PlatformAdapter adapter = registry.getAdapter(request.platformName());
        PlatformAccount account = accountRepository
                .findByPartnerIdAndPlatformName(partner.getId(), request.platformName())
                .orElseThrow(() -> new ResourceNotFoundException("Platform account record not found"));

        PlatformSyncResult result = adapter.connect(partner.getPartnerCode(), request.displayHandle());
        account.setExternalAccountId(result.externalAccountId());
        account.setDisplayHandle(result.displayHandle());
        account.setConnectionStatus(ConnectionStatus.CONNECTED);
        account.setIntegrationMode(result.integrationMode());
        account.setLastSyncedAt(result.syncedAt());
        account = accountRepository.save(account);

        return mapper.toPlatformAccountResponse(account, adapter);
    }

    @Transactional
    public PartnerDtos.PlatformAccountResponse disconnectAccount(DeliveryPartner partner, Long accountId) {
        PlatformAccount account = accountRepository.findByIdAndPartnerId(accountId, partner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Platform account not found"));

        account.setConnectionStatus(ConnectionStatus.DISCONNECTED);
        account.setExternalAccountId(null);
        account.setDisplayHandle(null);
        account = accountRepository.save(account);

        return mapper.toPlatformAccountResponse(account, registry.getAdapter(account.getPlatformName()));
    }

    private void ensurePlatformRowsExist(DeliveryPartner partner) {
        for (PlatformName name : PlatformName.values()) {
            if (accountRepository.findByPartnerIdAndPlatformName(partner.getId(), name).isEmpty()) {
                PlatformAccount account = new PlatformAccount();
                account.setPartner(partner);
                account.setPlatformName(name);
                account.setConnectionStatus(ConnectionStatus.DISCONNECTED);
                account.setIntegrationMode("DEMO");
                accountRepository.save(account);
            }
        }
    }
}
