package com.smartedcation.study.ai;

import lombok.Data;

/**
 * 大模型调用结果（带诊断信息，不包含密钥）
 */
@Data
public class LlmResult {

    /** 是否调用成功 */
    private boolean success;

    /** 模型返回的正文 */
    private String content;

    /** 失败原因（可直接展示给用户，已脱敏） */
    private String error;

    /** HTTP 状态码 */
    private Integer httpStatus;

    /** 实际请求地址（不含密钥，便于排查 base-url） */
    private String url;

    /** 上游响应片段（截断 + 脱敏） */
    private String raw;

    /** 耗时(毫秒) */
    private long costMs;
}
