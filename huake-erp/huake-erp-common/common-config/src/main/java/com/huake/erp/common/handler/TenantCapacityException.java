package com.huake.erp.common.handler;

public class TenantCapacityException extends RuntimeException {

    public TenantCapacityException(String msg) {
        super(msg);
    }
    public TenantCapacityException(String message, Throwable cause) {
        super(message, cause);
    }
}
