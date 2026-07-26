package org.example.web;

/** Thrown when a client exceeds the allowed request rate for an endpoint (mapped to HTTP 429). */
public class RateLimitExceededException extends RuntimeException {
    public RateLimitExceededException(String message) {
        super(message);
    }
}
