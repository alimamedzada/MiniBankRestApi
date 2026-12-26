package com.company.MiniBankWebAppByUsingRest.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

public class ErrorResponseDTO {

    private final int errorCode;
    private final String errorMessage;
    private final LocalDateTime timestamp;
    private final String path;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private final Map<String, String> fieldErrors;

    public ErrorResponseDTO(int errorCode, String errorMessage, String path, Map<String, String> fieldErrors) {
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.timestamp = LocalDateTime.now();
        this.path = path;
        this.fieldErrors = fieldErrors;
    }

    public static ErrorResponseDTO of(int errorCode, String errorMessage, String path) {
        return new ErrorResponseDTO(errorCode, errorMessage, path, null);
    }

    public static ErrorResponseDTO of(int errorCode, String errorMessage, String path, Map<String, String> fieldErrors) {
        return new ErrorResponseDTO(errorCode, errorMessage, path, fieldErrors);
    }

    public int getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getPath() {
        return path;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
