package com.smartedcation.study.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 生成今日规划请求
 */
@Data
public class PlanRequest {

    /** 用户输入的学习需求，例如：我想两个月内系统学会 Vue3 + Spring Boot，每天能学 3 小时 */
    private String requirement;

    /** 规划的目标日期，默认今天 */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    /** 是否把生成的任务自动写入 study_task */
    private Boolean autoSave = Boolean.FALSE;
}
