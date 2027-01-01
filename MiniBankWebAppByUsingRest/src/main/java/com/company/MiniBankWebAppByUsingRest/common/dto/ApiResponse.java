package com.company.MiniBankWebAppByUsingRest.common.dto;

public class ApiResponse<T> {

    private int errorCode;
    private String successMessage;
    private String errorMessage;
    private T obj;

    private ApiResponse() {
    }

    public static <T> ApiResponse<T> of(T obj) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setObj(obj);
        return response;
    }

    public static <T> ApiResponse<T> of(T obj, String successMessage) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setObj(obj);
        response.setSuccessMessage(successMessage);
        return response;
    }

    public static <T> ApiResponse<T> of(T obj, int errorCode, String errorMessage) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setObj(obj);
        response.setErrorCode(errorCode);
        response.setErrorMessage(errorMessage);
        return response;
    }

    public int getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(int errorCode) {
        this.errorCode = errorCode;
    }

    public String getSuccessMessage() {
        return successMessage;
    }

    public void setSuccessMessage(String successMessage) {
        this.successMessage = successMessage;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public T getObj() {
        return obj;
    }

    public void setObj(T obj) {
        this.obj = obj;
    }
}
