package com.lms.media.application.port;

public class TranscodingFailedException extends RuntimeException {

    public TranscodingFailedException(String message) {
        super(message);
    }

    public TranscodingFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
