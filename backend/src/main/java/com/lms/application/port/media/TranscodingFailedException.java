package com.lms.application.port.media;

public class TranscodingFailedException extends RuntimeException {

    public TranscodingFailedException(String message) {
        super(message);
    }

    public TranscodingFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
