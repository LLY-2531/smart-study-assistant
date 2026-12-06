package com.smartedcation.study.service;

import com.smartedcation.study.dto.AiGenerateVo;
import com.smartedcation.study.dto.AiReportPage;
import com.smartedcation.study.dto.PlanRequest;
import com.smartedcation.study.pojo.AiReport;

import java.time.LocalDate;

/**
 * AI Agent 服务
 */
public interface AiAgentService {

    /** 生成今日学习规划（可自动落地为任务） */
    AiGenerateVo generatePlan(PlanRequest request);

    /** 生成昨日学习复盘 */
    AiGenerateVo generateReview(LocalDate date);

    /** 历史报告分页 */
    AiReportPage history(String type, int page, int pageSize);

    /** 报告详情（含越权校验） */
    AiReport detail(Long id);
}
