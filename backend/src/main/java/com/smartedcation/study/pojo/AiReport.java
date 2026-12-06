package com.smartedcation.study.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * AI 报告记录
 */
@Data
public class AiReport {

    private Long id;
    private Long userId;
    private String reportType; //review 昨日复盘 / plan 今日规划
    private String content; //Markdown 正文
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate reportDate;
    private String requirement; //用户原始需求(plan)
    private String model; //生成模型，local 表示本地降级
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
