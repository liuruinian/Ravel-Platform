package com.ravel.system.domain.apiroute.port;

import com.ravel.system.domain.apiroute.OpenApiSource;
import java.util.List;

public interface OpenApiSourceRepository {
    OpenApiSource find(String code, boolean lock);
    List<OpenApiSource> enabled(String code);
    void insert(OpenApiSource source, String actor);
    void save(OpenApiSource source, String actor);
    void synchronizedDocument(OpenApiSource source, String checksum, String actor);
    void recordFailure(OpenApiSource source, String errorCode, String actor);
}
