package com.smartedcation.study.dto;

import lombok.Data;

import java.util.List;

/**
 * 某月打卡日历
 */
@Data
public class CheckinMonth {

    private String month; //yyyy-MM
    private List<String> dates; //已打卡日期 yyyy-MM-dd
    private Integer count; //本月打卡次数
}
