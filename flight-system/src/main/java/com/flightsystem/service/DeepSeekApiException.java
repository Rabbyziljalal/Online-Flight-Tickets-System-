package com.flightsystem.service;

import org.springframework.http.HttpStatus;

public class DeepSeekApiException extends RuntimeException {
    private final HttpStatus status;
    private final String userMessage;

    public DeepSeekApiException(HttpStatus status, String userMessage) {
        super(userMessage);
        this.status = status;
        this.userMessage = userMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getUserMessage() {
        return userMessage;
    }
}