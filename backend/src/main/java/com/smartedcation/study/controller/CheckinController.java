package com.smartedcation.study.controller;

import com.smartedcation.study.common.ApiResult;
import com.smartedcation.study.dto.CheckinMonth;
import com.smartedcation.study.dto.CheckinStatus;
import com.smartedcation.study.service.CheckinService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 每日打卡
 */
@Slf4j
@RestController
@RequestMapping("/checkins")
public class CheckinController {

    @Autowired
    private CheckinService checkinService;

    /**
     * 今日打卡状态
     */
    @GetMapping("/today")
    public ApiResult<CheckinStatus> today() {
        return ApiResult.ok(checkinService.today());
    }

    /**
     * 打卡（幂等：今天已打卡时不会报错，直接返回当前状态）
     */
    @PostMapping
    public ApiResult<CheckinStatus> checkin(@RequestBody(required = false) Map<String, String> body) {
        String note = body == null ? null : body.get("note");
        return ApiResult.ok(checkinService.checkin(note));
    }

    /**
     * 某月打卡日历，month=yyyy-MM
     */
    @GetMapping("/month")
    public ApiResult<CheckinMonth> month(@RequestParam(required = false) String month) {
        return ApiResult.ok(checkinService.month(month));
    }
}
