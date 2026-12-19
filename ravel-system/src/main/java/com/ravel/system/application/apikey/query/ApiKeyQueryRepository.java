package com.ravel.system.application.apikey.query;

import com.ravel.system.application.apikey.view.*;
import java.util.List;

public interface ApiKeyQueryRepository {
    ApiKeySummaryView summary(GetApiKeySummaryQuery query);
    PageResult<ApiKeyView> page(ListApiKeysQuery query);
    default List<ApiKeyView> list(ListApiKeysQuery query) { return page(query).items(); }
    ApiKeyView find(GetApiKeyDetailQuery query);
}
