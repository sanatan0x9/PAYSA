package com.sanatan.paysa.common;

import org.springframework.http.HttpStatus;

public record ApiError(String code, String message, HttpStatus status) {

    public static ApiError notFound(String message) {
        return new ApiError("NOT_FOUND", message, HttpStatus.NOT_FOUND);
    }

    public static ApiError conflict(String message) {
        return new ApiError("CONFLICT", message, HttpStatus.CONFLICT);
    }

    public static ApiError badRequest(String message) {
        return new ApiError("BAD_REQUEST", message, HttpStatus.BAD_REQUEST);
    }

    public static ApiError unprocessable(String message) {
        return new ApiError("UNPROCESSABLE_ENTITY", message, HttpStatus.UNPROCESSABLE_ENTITY);
    }

    public static ApiError tooManyRequests(String message) {
        return new ApiError("RATE_LIMITED", message, HttpStatus.TOO_MANY_REQUESTS);
    }

    public static ApiError serviceUnavailable(String message) {
        return new ApiError("PROVIDER_UNAVAILABLE", message, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
