package com.wzj.pythonreview.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ResultCode {

    SUCCESS(0, "ok"),
    PARAM_ERROR(40001, "参数校验失败"),
    UNAUTHORIZED(40100, "未登录或 Token 失效"),
    FORBIDDEN(40300, "无权限"),
    NOT_FOUND(40400, "资源不存在"),
    CONFLICT(40900, "业务冲突"),
    INTERNAL_ERROR(50000, "服务器内部错误"),
    JUDGE_FAILED(50001, "判题失败"),
    AI_REVIEW_FAILED(50002, "AI 评阅失败"),
    AI_OUTPUT_INVALID(50200, "AI 返回格式异常，请重试"),
    AI_UNAVAILABLE(50300, "未配置 AI 服务");

    private final int code;
    private final String message;
}
