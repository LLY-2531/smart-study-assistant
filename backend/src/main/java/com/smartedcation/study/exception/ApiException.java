package com.smartedcation.study.exception;

import lombok.Getter;

/**
 * 学习助手模块业务异常，携带统一返回码
 */
@Getter
public class ApiException extends RuntimeException {

    private final int code;

    public ApiException(int code, String message) {
        super(message);
        this.code = code;
    }

    /** 参数错误 */
    public static ApiException badRequest(String message) {
        return new ApiException(400, message);
    }

    /** 越权访问他人数据 */
    public static ApiException forbidden(String message) {
        return new ApiException(403, message);
    }

    /** 资源不存在 */
    public static ApiException notFound(String message) {
        return new ApiException(404, message);
    }

    public static ApiException serverError(String message) {
        return new ApiException(500, message);
    }
}
