package com.smartedcation.study.controller;

import com.smartedcation.study.ai.AiProperties;
import com.smartedcation.study.ai.LlmClient;
import com.smartedcation.study.ai.LlmResult;
import com.smartedcation.study.common.ApiResult;
import com.smartedcation.study.dto.AiGenerateVo;
import com.smartedcation.study.dto.AiReportPage;
import com.smartedcation.study.dto.AiStatusVo;
import com.smartedcation.study.dto.PlanRequest;
import com.smartedcation.study.pojo.AiReport;
import com.smartedcation.study.service.AiAgentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Agent：昨日复盘 / 今日规划 / 历史报告
 */
@Slf4j
@RestController
@RequestMapping("/ai")
public class AiAgentController {

    @Autowired
    private AiAgentService aiAgentService;
    @Autowired
    private LlmClient llmClient;
    @Autowired
    private AiProperties aiProperties;

    /**
     * 大模型接入状态（只返回模型名，不含地址与密钥）
     */
    @GetMapping("/status")
    public ApiResult<AiStatusVo> status() {
        AiStatusVo vo = new AiStatusVo();
        vo.setAvailable(llmClient.available());
        vo.setModel(aiProperties.getModel());
        return ApiResult.ok(vo);
    }

    /**
     * 连通性自测：只返回是否成功与失败原因，不暴露请求地址与密钥
     */
    @PostMapping("/test")
    public ApiResult<Map<String, Object>> test() {
        LlmResult llm = llmClient.chatMessagesForResult(List.of(
                Map.of("role", "system", "content", "你是连通性测试助手，只回复两个字：可用"),
                Map.of("role", "user", "content", "ping")));

        Map<String, Object> result = new HashMap<>();
        result.put("success", llm.isSuccess());
        result.put("model", aiProperties.getModel());
        result.put("httpStatus", llm.getHttpStatus());
        result.put("costMs", llm.getCostMs());
        result.put("message", llm.isSuccess() ? "大模型连接正常" : llm.getError());
        result.put("sample", llm.isSuccess()
                ? (llm.getContent().length() > 60 ? llm.getContent().substring(0, 60) : llm.getContent())
                : null);
        return ApiResult.ok(result);
    }

    /**
     * 生成今日学习规划
     */
    @PostMapping("/generate-plan")
    public ApiResult<AiGenerateVo> generatePlan(@RequestBody PlanRequest request) {
        return ApiResult.ok(aiAgentService.generatePlan(request));
    }

    /**
     * 生成昨日学习复盘（date 可选，默认昨天）
     */
    @PostMapping("/generate-review")
    public ApiResult<AiGenerateVo> generateReview(
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        return ApiResult.ok(aiAgentService.generateReview(date));
    }

    /**
     * 历史报告分页，type=review/plan 可选
     */
    @GetMapping("/report/history")
    public ApiResult<AiReportPage> history(@RequestParam(required = false) String type,
                                           @RequestParam(defaultValue = "1") Integer page,
                                           @RequestParam(defaultValue = "10") Integer pageSize) {
        return ApiResult.ok(aiAgentService.history(type, page, pageSize));
    }

    /**
     * 报告详情
     */
    @GetMapping("/report/{id}")
    public ApiResult<AiReport> detail(@PathVariable Long id) {
        return ApiResult.ok(aiAgentService.detail(id));
    }
}
