package com.smartedcation.study.service;

import com.smartedcation.study.dto.CheckinMonth;
import com.smartedcation.study.dto.CheckinStatus;

/**
 * 每日打卡服务
 */
public interface CheckinService {

    /** 今日打卡状态（含连续天数） */
    CheckinStatus today();

    /** 打卡（幂等，重复打卡不报错） */
    CheckinStatus checkin(String note);

    /** 某月打卡日历 */
    CheckinMonth month(String month);

    /** 连续打卡天数 */
    int streakDays(Long userId);

    int totalDays(Long userId);
}
