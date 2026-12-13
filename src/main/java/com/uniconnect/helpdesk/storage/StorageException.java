package com.uniconnect.helpdesk.storage;

// Unchecked, so a failed upload also rolls back the reply or ticket it belongs to
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
