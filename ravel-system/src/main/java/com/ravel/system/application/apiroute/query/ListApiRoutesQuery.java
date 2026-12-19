package com.ravel.system.application.apiroute.query;

public record ListApiRoutesQuery(String serviceName, String keyword, String status, int page, int size) { }
