package com.smartedcation.study.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.smartedcation.pojo.PageResult;
import com.smartedcation.study.common.UserContext;
import com.smartedcation.study.dto.DiarySaveRequest;
import com.smartedcation.study.dto.DiarySaveResult;
import com.smartedcation.study.exception.ApiException;
import com.smartedcation.study.mapper.StudyDiaryMapper;
import com.smartedcation.study.pojo.StudyDiary;
import com.smartedcation.study.service.StudyDiaryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Slf4j
@Service
public class StudyDiaryServiceImpl implements StudyDiaryService {

    private static final int MAX_LENGTH = 5000;

    @Autowired
    private StudyDiaryMapper diaryMapper;

    @Override
    public DiarySaveResult save(DiarySaveRequest request) {
        Long userId = UserContext.currentUserId();

        if (request == null || request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw ApiException.badRequest("日记内容不能为空");
        }
        String content = request.getContent().trim();
        if (content.length() > MAX_LENGTH) {
            throw ApiException.badRequest("日记内容不能超过 " + MAX_LENGTH + " 字");
        }

        LocalDate date = request.getDiaryDate() == null ? LocalDate.now() : request.getDiaryDate();
        if (date.isAfter(LocalDate.now())) {
            throw ApiException.badRequest("不能给未来的日期写日记");
        }

        String mood = request.getMood();
        if (mood != null && mood.length() > 10) {
            throw ApiException.badRequest("状态标签过长");
        }

        // 字数按去掉空白后的字符数算，避免大段换行影响统计
        int wordCount = content.replaceAll("\\s", "").length();

        StudyDiary sameDay = diaryMapper.getByDate(userId, date);
        StudyDiary diary = new StudyDiary();
        diary.setUserId(userId);
        diary.setDiaryDate(date);
        diary.setContent(content);
        diary.setMood(mood);
        diary.setWordCount(wordCount);

        boolean created;
        if (sameDay == null) {
            diaryMapper.insert(diary);
            created = true;
        } else {
            // 同一天重复提交 -> 覆盖更新，不新增记录
            diary.setId(sameDay.getId());
            diaryMapper.update(diary);
            diary.setCreatedAt(sameDay.getCreatedAt());
            created = false;
        }
        diary.setUpdatedAt(LocalDateTime.now());

        log.info("{}学习日记: userId={}, date={}, 字数={}", created ? "新增" : "更新", userId, date, wordCount);
        return new DiarySaveResult(diary.getId(), created, diary);
    }

    @Override
    public StudyDiary getByDate(LocalDate date) {
        Long userId = UserContext.currentUserId();
        LocalDate target = date == null ? LocalDate.now() : date;
        return diaryMapper.getByDate(userId, target);
    }

    @Override
    public List<StudyDiary> month(String month) {
        Long userId = UserContext.currentUserId();
        YearMonth ym;
        try {
            ym = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
        } catch (Exception e) {
            throw ApiException.badRequest("月份格式应为 yyyy-MM");
        }
        return diaryMapper.listMonth(userId, ym.atDay(1), ym.atEndOfMonth());
    }

    @Override
    public PageResult<StudyDiary> page(int page, int pageSize, String keyword) {
        Long userId = UserContext.currentUserId();
        int p = page < 1 ? 1 : page;
        int s = pageSize < 1 ? 10 : Math.min(pageSize, 50);

        PageHelper.startPage(p, s);
        List<StudyDiary> list = diaryMapper.page(userId, keyword);
        Page<StudyDiary> pageInfo = (Page<StudyDiary>) list;
        return new PageResult<>(pageInfo.getTotal(), pageInfo.getResult());
    }

    @Override
    public void delete(Long id) {
        Long userId = UserContext.currentUserId();
        StudyDiary exist = diaryMapper.getById(id);
        if (exist == null) {
            throw ApiException.notFound("日记不存在");
        }
        if (!userId.equals(exist.getUserId())) {
            throw ApiException.forbidden("无权删除该日记");
        }
        diaryMapper.delete(id, userId);
        log.info("删除学习日记: userId={}, id={}", userId, id);
    }
}
