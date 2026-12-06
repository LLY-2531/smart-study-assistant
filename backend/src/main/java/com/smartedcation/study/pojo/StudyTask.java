package com.smartedcation.study.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学习任务
 */
@Data
public class StudyTask {

    private Long id;
    private Long userId; //所属用户ID(emp.id)
    private String title; //任务名称
    private String description; //任务备注
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate taskDate; //计划学习日期
    private Integer status; //0待完成 1已完成 2放弃
    private String category; //分类
    private BigDecimal planHours; //计划学习时长(小时)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline; //截止时间
    private Integer source; //0手动创建 1AI规划导入
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
