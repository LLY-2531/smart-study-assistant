package com.smartedcation.study.exception;

import com.smartedcation.study.common.ApiResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 学习助手模块异常处理（只作用于 com.smartedcation.study 下的 Controller，
 * 不影响原有 HR 模块的 GlobalExceptionHandler）
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.smartedcation.study")
public class StudyExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ApiResult<Void> handleApiException(ApiException e) {
        log.warn("学习助手业务异常: code={}, msg={}", e.getCode(), e.getMessage());
        return ApiResult.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(BindException.class)
    public ApiResult<Void> handleBindException(BindException e) {
        String msg = e.getBindingResult().getFieldErrors().isEmpty()
                ? "参数校验失败"
                : e.getBindingResult().getFieldErrors().get(0).getDefaultMessage();
        return ApiResult.fail(400, msg);
    }

    @ExceptionHandler(Exception.class)
    public ApiResult<Void> handleException(Exception e) {
        log.error("学习助手模块异常", e);
        return ApiResult.fail(500, "服务异常, 请稍后重试");
    }
}
