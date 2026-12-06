package com.example.credit.application.ai;

/**
 * AI 服务不可用（网络/限流/鉴权失败）。
 * 语义：可重试，接口层翻译为 503；与"输出不合法"严格区分。
 */
public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(String message) {
        super(message);
    }

    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
