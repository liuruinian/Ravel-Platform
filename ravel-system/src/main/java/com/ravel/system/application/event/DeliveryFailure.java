package com.ravel.system.application.event;

/** Only classified, credential-free error codes may travel into the retry log. */
public final class DeliveryFailure extends RuntimeException {
    private final boolean retryable;
    public DeliveryFailure(String code, boolean retryable) {
        super(code != null && code.matches("[A-Z0-9_]{1,100}") ? code : "DELIVERY_FAILED");
        this.retryable = retryable;
    }
    public boolean retryable() { return retryable; }
}
