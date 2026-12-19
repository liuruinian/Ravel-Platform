package com.ravel.system.domain.apikey.port;

import com.ravel.system.domain.apikey.model.ApiKeyBinding;

public interface ApiKeyRepository {
    long nextId();
    ApiKeyBinding find(String tenantId, long id);
    void insert(ApiKeyBinding binding, String operator);
    void save(ApiKeyBinding binding, long previousVersion, String operator);
}
