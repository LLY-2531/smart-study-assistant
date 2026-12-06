package com.smartedcation.study.common;

import lombok.Data;

/**
 * 学习助手模块统一返回结果
 * code：200 成功 / 400 参数错误 / 401 未登录 / 403 越权 / 500 服务异常
 */
@Data
public class ApiResult<T> {

    private Integer code;
    private String msg;
    private T data;

    public ApiResult(Integer code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(200, "success", data);
    }

    public static ApiResult<Void> ok() {
        return new ApiResult<>(200, "success", null);
    }

    public static <T> ApiResult<T> fail(Integer code, String msg) {
        return new ApiResult<>(code, msg, null);
    }
}
