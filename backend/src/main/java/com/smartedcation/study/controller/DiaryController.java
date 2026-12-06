package com.smartedcation.study.controller;

import com.smartedcation.pojo.PageResult;
import com.smartedcation.study.common.ApiResult;
import com.smartedcation.study.dto.DiarySaveRequest;
import com.smartedcation.study.dto.DiarySaveResult;
import com.smartedcation.study.pojo.StudyDiary;
import com.smartedcation.study.service.StudyDiaryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 学习日记：一天一篇，重复提交覆盖更新
 */
@Slf4j
@RestController
@RequestMapping("/diaries")
public class DiaryController {

    @Autowired
    private StudyDiaryService studyDiaryService;

    /**
     * 保存 / 更新当天日记
     */
    @PostMapping
    public ApiResult<DiarySaveResult> save(@RequestBody DiarySaveRequest request) {
        return ApiResult.ok(studyDiaryService.save(request));
    }

    /**
     * 查某天日记（没有返回 data=null）
     */
    @GetMapping("/date")
    public ApiResult<StudyDiary> getByDate(@RequestParam(required = false)
                                           @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        return ApiResult.ok(studyDiaryService.getByDate(date));
    }

    /**
     * 某月写过日记的日期，用于日历标记
     */
    @GetMapping("/month")
    public ApiResult<List<StudyDiary>> month(@RequestParam(required = false) String month) {
        return ApiResult.ok(studyDiaryService.month(month));
    }

    /**
     * 历史日记分页
     */
    @GetMapping
    public ApiResult<PageResult<StudyDiary>> page(@RequestParam(defaultValue = "1") Integer page,
                                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                                  @RequestParam(required = false) String keyword) {
        return ApiResult.ok(studyDiaryService.page(page, pageSize, keyword));
    }

    @DeleteMapping("/{id}")
    public ApiResult<Void> delete(@PathVariable Long id) {
        studyDiaryService.delete(id);
        return ApiResult.ok();
    }
}
