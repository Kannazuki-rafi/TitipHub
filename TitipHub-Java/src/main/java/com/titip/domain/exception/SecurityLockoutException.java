package com.titip.domain.exception;

public class SecurityLockoutException extends StorageDomainException {
    public SecurityLockoutException(String message) {
        super(message);
    }
}
