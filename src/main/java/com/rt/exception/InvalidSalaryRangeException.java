package com.rt.exception;

public class InvalidSalaryRangeException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidSalaryRangeException(String message) {
        super(message);
    }
}
