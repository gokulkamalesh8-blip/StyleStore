package com.example.stylestore.exception;

public class RetryableWebhookException extends RuntimeException {
    public RetryableWebhookException(String message) {
        super(message);
    }
}
