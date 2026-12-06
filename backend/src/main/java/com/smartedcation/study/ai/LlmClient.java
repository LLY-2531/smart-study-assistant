package com.smartedcation.study.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 大模型调用客户端（OpenAI 兼容 /chat/completions）
 *
 * 用 JDK 原生 HttpClient 而不是 RestTemplate：
 * HttpURLConnection 遇到 401 会直接抛 "cannot retry due to server authentication"，
 * 拿不到上游的错误响应体，不利于排查；JDK HttpClient 会正常返回状态码和 body。
 *
 * 失败不抛异常，返回 LlmResult（含诊断信息），调用方按需降级。
 */
@Slf4j
@Component
public class LlmClient {

    private static final int RAW_LIMIT = 300;

    @Autowired
    private AiProperties properties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private HttpClient httpClient;

    @PostConstruct
    public void init() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        log.info("AI 接入: available={}, model={}, url={}, key={}（密钥仅在服务端使用，接口不会返回）",
                available(), properties.getModel(), resolvedUrl(), available() ? keyPreview() : "未配置");
    }

    /**
     * 密钥脱敏预览，只保留前 3 位和后 4 位，无法还原
     */
    public String keyPreview() {
        String key = properties.getApiKey();
        if (!StringUtils.hasText(key)) {
            return "";
        }
        if (key.length() <= 8) {
            return "****";
        }
        return key.substring(0, 3) + "****" + key.substring(key.length() - 4);
    }

    /**
     * 当前是否具备真实大模型调用条件：
     * 开关打开 + 密钥非空 + 长度合理 + 不是示例占位符（避免忘改配置时以为接通了）
     */
    public boolean available() {
        if (!properties.isEnabled()) {
            return false;
        }
        String key = properties.getApiKey();
        if (!StringUtils.hasText(key)) {
            return false;
        }
        String k = key.trim();
        if (k.length() < 20) {
            return false;
        }
        String lower = k.toLowerCase();
        return !(lower.contains("xxx") || lower.contains("你的") || lower.contains("填")
                || lower.contains("your") || lower.contains("example"));
    }

    /**
     * 实际请求地址（base-url 已含 /chat/completions 时不再重复拼接）
     */
    public String resolvedUrl() {
        String base = properties.getBaseUrl();
        if (!StringUtils.hasText(base)) {
            base = "https://api.deepseek.com/v1";
        }
        base = base.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("/chat/completions")) {
            return base;
        }
        return base + "/chat/completions";
    }

    /**
     * 单轮对话，失败返回 null
     */
    public String chat(String systemPrompt, String userPrompt) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", userPrompt));
        return chatMessages(messages);
    }

    /**
     * 多轮对话，失败返回 null（走本地降级）
     */
    public String chatMessages(List<Map<String, String>> messages) {
        LlmResult result = chatMessagesForResult(messages);
        if (!result.isSuccess()) {
            log.warn("调用大模型失败, 降级为本地生成: {} | url={}", result.getError(), result.getUrl());
        }
        return result.isSuccess() ? result.getContent() : null;
    }

    /**
     * 多轮对话，返回详细结果（供 /ai/test 诊断）
     */
    @SuppressWarnings("unchecked")
    public LlmResult chatMessagesForResult(List<Map<String, String>> messages) {
        LlmResult result = new LlmResult();
        result.setUrl(resolvedUrl());

        // 明显的协议/地址配置错误，直接返回可读原因，不再发无意义的请求
        String protocolHint = protocolHint();
        if (protocolHint != null) {
            result.setError(protocolHint);
            return result;
        }

        if (!available()) {
            result.setError(properties.isEnabled()
                    ? "ai.api-key 未配置或仍是占位符：密钥需 ≥20 位，且不能包含 xxx / 你的 / 填 等字样"
                    : "ai.enabled=false，大模型已关闭");
            return result;
        }

        long start = System.currentTimeMillis();
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", properties.getModel());
            body.put("temperature", 0.7);
            body.put("stream", false);
            body.put("messages", messages);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(result.getUrl()))
                    .timeout(Duration.ofMillis(properties.getTimeout() == null ? 90000 : properties.getTimeout()))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + properties.getApiKey().trim())
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            int status = response.statusCode();
            String rawBody = response.body();
            result.setHttpStatus(status);

            if (status >= 400) {
                result.setRaw(snippetText(rawBody));
                result.setError("HTTP " + status + "（" + statusHint(status) + "）：" + snippetText(rawBody));
            } else if (!StringUtils.hasText(rawBody)) {
                result.setError("接口返回空响应（HTTP " + status + "）");
            } else {
                Map<String, Object> resp = null;
                try {
                    resp = objectMapper.readValue(rawBody, Map.class);
                } catch (Exception parseEx) {
                    result.setRaw(snippetText(rawBody));
                    result.setError("响应不是合法 JSON：" + snippetText(rawBody));
                }
                if (resp != null) {
                    String content = extractContent(resp);
                    if (content == null) {
                        // 有些厂商出错时仍返回 HTTP 200，把错误包在 body 里（如智谱 404 NOT_FOUND）
                        result.setRaw(snippetText(rawBody));
                        result.setError("响应中没有 choices/message/content，原始响应：" + snippetText(rawBody));
                    } else {
                        result.setSuccess(true);
                        result.setContent(content);
                    }
                }
            }
        } catch (java.net.http.HttpTimeoutException e) {
            result.setError("请求超时（" + properties.getTimeout() + "ms），可调大 ai.timeout");
        } catch (java.net.ConnectException e) {
            result.setError("连接失败，地址不可达或网络被拦截：" + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            result.setError("请求被中断");
        } catch (Exception e) {
            result.setError("调用异常：" + e.getClass().getSimpleName() + " - " + e.getMessage());
        } finally {
            result.setCostMs(System.currentTimeMillis() - start);
        }
        return result;
    }

    // ==================== 内部方法 ====================

    @SuppressWarnings("unchecked")
    private String extractContent(Map<String, Object> resp) {
        if (resp == null) {
            return null;
        }
        Object choices = resp.get("choices");
        if (!(choices instanceof List) || ((List<Object>) choices).isEmpty()) {
            return null;
        }
        Object first = ((List<Object>) choices).get(0);
        if (!(first instanceof Map)) {
            return null;
        }
        Object message = ((Map<String, Object>) first).get("message");
        if (!(message instanceof Map)) {
            return null;
        }
        Object content = ((Map<String, Object>) message).get("content");
        if (content instanceof String s) {
            return s.isBlank() ? null : s.trim();
        }
        return null;
    }

    /**
     * 识别常见的端点协议错误，给出可直接照抄的正确地址
     */
    private String protocolHint() {
        String base = properties.getBaseUrl();
        if (!StringUtils.hasText(base)) {
            return null;
        }
        String b = base.trim().toLowerCase();
        if (b.endsWith("/anthropic") || b.contains("/anthropic/")) {
            return "base-url 填的是 Anthropic 协议端点（" + base + "），本项目走 OpenAI 兼容协议。"
                    + "智谱请改成 https://open.bigmodel.cn/api/paas/v4"
                    + "（GLM Coding Plan 套餐用 https://open.bigmodel.cn/api/coding/paas/v4）";
        }
        if (b.endsWith("/responses")) {
            return "base-url 填的是 OpenAI Responses 协议端点，本项目走 Chat Completions 协议，请换成 .../v1";
        }
        return null;
    }

    private String statusHint(int status) {
        return switch (status) {
            case 401, 403 -> "密钥无效或无权限，检查 api-key 是否正确/是否过期";
            case 404 -> "接口路径不存在，检查 base-url 是否以 /v1 或 /v4 结尾（不要带 /chat/completions）";
            case 429 -> "触发限流或并发限制（智谱免费模型并发为 1），稍后重试";
            default -> status >= 500 ? "上游服务异常" : "请求被拒绝";
        };
    }

    /**
     * 截断 + 抹掉可能被回显的密钥
     */
    private String snippetText(String text) {
        if (text == null) {
            return "";
        }
        String s = text.trim();
        String key = properties.getApiKey();
        if (StringUtils.hasText(key)) {
            s = s.replace(key.trim(), "***");
        }
        return s.length() > RAW_LIMIT ? s.substring(0, RAW_LIMIT) + "…" : s;
    }
}
