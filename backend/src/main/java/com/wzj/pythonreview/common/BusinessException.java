package com.wzj.pythonreview.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    private final int code;

    private BusinessException(HttpStatus status, int code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public static BusinessException notFound(String message) {
        return new BusinessException(HttpStatus.NOT_FOUND, ResultCode.NOT_FOUND.getCode(), message);
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, ResultCode.CONFLICT.getCode(), message);
    }

    public static BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, ResultCode.PARAM_ERROR.getCode(), message);
    }

    public static BusinessException badGateway(String message) {
        return new BusinessException(HttpStatus.BAD_GATEWAY, ResultCode.AI_OUTPUT_INVALID.getCode(), message);
    }

    public static BusinessException serviceUnavailable(String message) {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, ResultCode.AI_UNAVAILABLE.getCode(), message);
    }
}
