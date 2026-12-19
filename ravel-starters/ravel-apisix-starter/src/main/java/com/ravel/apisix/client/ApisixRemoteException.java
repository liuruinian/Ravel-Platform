package com.ravel.apisix.client;

/** Never retain remote body, response headers, or a WebClient exception carrying credentials. */
public final class ApisixRemoteException extends RuntimeException {
    private final boolean retryable;

    public ApisixRemoteException(String classification, boolean retryable) {
        super(classification);
        this.retryable = retryable;
    }

    public boolean retryable() { return retryable; }

    static ApisixRemoteException http(int status) {
        return new ApisixRemoteException("APISIX_HTTP_" + status, status == 408 || status == 429 || status >= 500);
    }
}
