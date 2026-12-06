package com.smartedcation.study.ai;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 大模型配置（OpenAI 兼容协议）
 * 密钥只放后端环境变量：DEEPSEEK_API_KEY，不提交到代码仓库
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /** 是否启用水大模型；关闭或未配置密钥时自动走本地降级生成 */
    private boolean enabled = true;

    /** OpenAI 兼容地址，例如 https://api.deepseek.com/v1 */
    private String baseUrl = "https://api.deepseek.com/v1";

    /** 模型名，例如 deepseek-chat */
    private String model = "deepseek-chat";

    /** 接口密钥，建议通过环境变量 DEEPSEEK_API_KEY 注入 */
    private String apiKey;

    /**
     * 大模型调用失败时是否降级为本地规则生成。
     * 默认 false：只用大模型回答，失败直接返回友好错误，避免用户拿到规则化答案
     */
    private boolean fallbackEnabled = false;

    /** 读超时(毫秒)，大模型生成较慢 */
    private Integer timeout = 90000;}
