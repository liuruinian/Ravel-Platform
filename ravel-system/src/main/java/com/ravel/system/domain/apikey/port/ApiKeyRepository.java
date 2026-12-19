package com.ravel.system.domain.apikey.port;

import com.ravel.system.domain.apikey.model.ApiKeyBinding;

public interface ApiKeyRepository {
    ApiKeyBinding findById(long id);
    void save(ApiKeyBinding binding);
}
