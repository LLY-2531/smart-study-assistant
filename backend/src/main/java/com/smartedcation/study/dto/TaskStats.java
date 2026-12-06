package com.smartedcation.study.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 每日任务指标（仪表盘 / 打卡页共用）
 */
@Data
public class TaskStats {

    private Integer total; //当日任务总数
    private Integer finished; //已完成
    private Integer pending; //待完成
    private Integer abandoned; //已放弃
    private Double rate; //完成率（0-100，保留一位小数）
    private BigDecimal planHours; //计划总时长
    private BigDecimal finishedHours; //已完成任务时长
    private Boolean checkedIn; //今日是否已打卡
    private Integer streak; //连续打卡天数
    private Integer totalCheckinDays; //累计打卡天数
}
