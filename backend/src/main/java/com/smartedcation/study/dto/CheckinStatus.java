package com.smartedcation.study.dto;

import lombok.Data;

/**
 * 今日打卡状态
 */
@Data
public class CheckinStatus {

    private Boolean checkedIn; //今日是否已打卡
    private String checkinTime; //打卡时间
    private Integer streak; //连续打卡天数
    private Integer totalDays; //累计打卡天数
}
