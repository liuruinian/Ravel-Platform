package com.ravel.system.application.apikey.query;

import com.ravel.system.application.apikey.view.ApiKeyAuthorizationView;

public interface ApiKeyAuthorizationQueryRepository {
    ApiKeyAuthorizationView selection(ListApiKeyAuthorizedRoutesQuery query);
}
