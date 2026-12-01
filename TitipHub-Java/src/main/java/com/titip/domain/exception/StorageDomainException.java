package com.titip.domain.exception;

public class StorageDomainException extends RuntimeException {
    public StorageDomainException(String message) {
        super(message);
    }

    public StorageDomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
