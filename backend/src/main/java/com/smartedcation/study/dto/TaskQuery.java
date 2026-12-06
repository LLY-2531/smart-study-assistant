package com.smartedcation.study.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 任务列表查询参数
 */
@Data
public class TaskQuery {

    private Integer page = 1;
    private Integer pageSize = 10;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate date; //计划日期，为空表示不限

    private Integer status; //0待完成 1已完成 2放弃
    private String category;
    private String keyword; //标题/描述模糊搜索
}
