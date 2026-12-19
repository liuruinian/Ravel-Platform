package com.ravel.system.application.tenant.query;

import com.ravel.system.application.tenant.TenantView;
import com.ravel.system.domain.tenant.TenantRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ListTenantsQueryHandler {
    private final TenantRepository tenantRepository;

    public ListTenantsQueryHandler(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    public List<TenantView> handle(ListTenantsQuery query) {
        return tenantRepository.findAll().stream().map(TenantView::from).toList();
    }
}
