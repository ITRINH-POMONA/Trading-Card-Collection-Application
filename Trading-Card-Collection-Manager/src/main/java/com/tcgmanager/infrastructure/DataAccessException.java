package com.tcgmanager.infrastructure;

/** A storage failure (database or file system), unchecked so the layers above stay storage-agnostic. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) { super(message, cause); }
}
