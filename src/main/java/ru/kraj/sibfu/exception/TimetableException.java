package ru.kraj.sibfu.exception;

public class TimetableException extends RuntimeException {

    public TimetableException(String message) {
        super(message);
    }

    public TimetableException(String message, Throwable cause) {
        super(message, cause);
    }
}
