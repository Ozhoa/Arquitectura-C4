package com.sri.model;

public class ApiResponse<T> {
    private boolean success;
    private String message;
    private T data;
    private String errorCode;
    private long timestamp;

    private ApiResponse() { this.timestamp = System.currentTimeMillis(); }

    public static <T> ApiResponse<T> ok(T data) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = true; r.data = data; return r;
    }
    public static <T> ApiResponse<T> ok(T data, String message) {
        ApiResponse<T> r = ok(data); r.message = message; return r;
    }
    public static <T> ApiResponse<T> error(String message, String code) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = false; r.message = message; r.errorCode = code; return r;
    }

    public boolean isSuccess()   { return success; }
    public String getMessage()   { return message; }
    public T getData()           { return data; }
    public String getErrorCode() { return errorCode; }
    public long getTimestamp()   { return timestamp; }
}
