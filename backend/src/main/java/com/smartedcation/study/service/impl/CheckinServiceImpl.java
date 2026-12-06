package com.smartedcation.study.service.impl;

import com.smartedcation.study.common.UserContext;
import com.smartedcation.study.dto.CheckinMonth;
import com.smartedcation.study.dto.CheckinStatus;
import com.smartedcation.study.mapper.StudyCheckinMapper;
import com.smartedcation.study.pojo.StudyCheckin;
import com.smartedcation.study.service.CheckinService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
public class CheckinServiceImpl implements CheckinService {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private StudyCheckinMapper checkinMapper;

    @Override
    public CheckinStatus today() {
        return buildStatus(UserContext.currentUserId());
    }

    @Override
    public CheckinStatus checkin(String note) {
        Long userId = UserContext.currentUserId();
        LocalDate today = LocalDate.now();
        String safeNote = note == null ? null : (note.length() > 200 ? note.substring(0, 200) : note);
        try {
            checkinMapper.insert(userId, today, safeNote);
            log.info("打卡成功: userId={}, date={}", userId, today);
        } catch (DuplicateKeyException e) {
            // 唯一索引 uk_user_date 保证一天一条，重复提交直接视为已打卡
            log.info("今日已打卡, 忽略重复提交: userId={}, date={}", userId, today);
        }
        return buildStatus(userId);
    }

    @Override
    public CheckinMonth month(String month) {
        Long userId = UserContext.currentUserId();
        YearMonth ym;
        try {
            ym = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
        } catch (Exception e) {
            throw com.smartedcation.study.exception.ApiException.badRequest("月份格式应为 yyyy-MM");
        }
        List<LocalDate> dates = checkinMapper.datesBetween(userId, ym.atDay(1), ym.atEndOfMonth());

        CheckinMonth result = new CheckinMonth();
        result.setMonth(ym.toString());
        result.setDates(dates.stream().map(LocalDate::toString).toList());
        result.setCount(dates.size());
        return result;
    }

    @Override
    public int streakDays(Long userId) {
        List<LocalDate> recent = checkinMapper.recentDates(userId, 500);
        if (recent == null || recent.isEmpty()) {
            return 0;
        }
        LocalDate today = LocalDate.now();
        LocalDate start;
        if (recent.get(0).equals(today)) {
            start = today;
        } else if (recent.get(0).equals(today.minusDays(1))) {
            // 今天还没打卡，但昨天打了，连续记录仍然有效
            start = today.minusDays(1);
        } else {
            return 0;
        }

        int streak = 0;
        LocalDate expect = start;
        for (LocalDate d : recent) {
            if (d.equals(expect)) {
                streak++;
                expect = expect.minusDays(1);
            } else if (d.isBefore(expect)) {
                break;
            }
        }
        return streak;
    }

    @Override
    public int totalDays(Long userId) {
        return checkinMapper.countAll(userId);
    }

    private CheckinStatus buildStatus(Long userId) {
        LocalDate today = LocalDate.now();
        StudyCheckin checkin = checkinMapper.findByDate(userId, today);

        CheckinStatus status = new CheckinStatus();
        status.setCheckedIn(checkin != null);
        if (checkin != null && checkin.getCreatedAt() != null) {
            status.setCheckinTime(checkin.getCreatedAt().format(DATE_TIME_FMT));
        }
        status.setStreak(streakDays(userId));
        status.setTotalDays(checkinMapper.countAll(userId));
        return status;
    }
}
