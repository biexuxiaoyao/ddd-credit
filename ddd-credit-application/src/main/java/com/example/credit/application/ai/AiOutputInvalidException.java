package com.example.credit.application.ai;

/**
 * AI 输出不合法（解析失败/字段缺失/未知枚举/置信度过低）。
 * 语义：不是网络问题，重试前应先修提示词或换模型，接口层翻译为 422。
 */
public class AiOutputInvalidException extends RuntimeException {

    public AiOutputInvalidException(String message) {
        super(message);
    }

    public AiOutputInvalidException(String message, Throwable cause) {
        super(message, cause);
    }
}
