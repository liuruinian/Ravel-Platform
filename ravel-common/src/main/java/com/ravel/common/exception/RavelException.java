package com.ravel.common.exception;

public class RavelException extends RuntimeException {
    private final String code;

    public RavelException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
