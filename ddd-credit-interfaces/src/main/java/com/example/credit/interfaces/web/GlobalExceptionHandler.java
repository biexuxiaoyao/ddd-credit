package com.example.credit.interfaces.web;

import com.example.credit.domain.shared.DomainException;
import com.example.credit.application.concurrence.BreakerOpenException;
import com.example.credit.application.concurrence.LockAcquireFailedException;
import com.example.credit.application.concurrence.RateLimitRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理——接口层把领域/基础设施异常翻译为 HTTP 语义：
 * 业务规则违规 400；限流 429；获取锁失败 409；熔断 503；未知 500。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RateLimitRejectedException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public ApiResponse<Void> handleRateLimit(RateLimitRejectedException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(BreakerOpenException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiResponse<Void> handleBreakerOpen(BreakerOpenException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(LockAcquireFailedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiResponse<Void> handleLockFailed(LockAcquireFailedException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(DomainException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleDomain(DomainException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleUnexpected(Exception e) {
        return ApiResponse.fail("服务器内部错误: " + e.getMessage());
    }
}
