package com.project.LMS.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Standard API response wrapper that includes the HTTP status code and reason phrase
 * alongside either the response payload or an error message.
 */
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private final int code;
    private final String status;
    private final T data;
    private final String error;

    private ApiResponse(int code, String status, T data, String error) {
        this.code = code;
        this.status = status;
        this.data = data;
        this.error = error;
    }

    public static <T> ApiResponse<T> success(HttpStatus httpStatus, T data) {
        return new ApiResponse<>(httpStatus.value(), httpStatus.getReasonPhrase(), data, null);
    }

    public static ApiResponse<Void> error(HttpStatus httpStatus, String error) {
        return new ApiResponse<>(httpStatus.value(), httpStatus.getReasonPhrase(), null, error);
    }
}
