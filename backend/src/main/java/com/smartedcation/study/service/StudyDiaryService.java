package com.smartedcation.study.service;

import com.smartedcation.pojo.PageResult;
import com.smartedcation.study.dto.DiarySaveRequest;
import com.smartedcation.study.dto.DiarySaveResult;
import com.smartedcation.study.pojo.StudyDiary;

import java.time.LocalDate;
import java.util.List;

/**
 * 学习日记
 */
public interface StudyDiaryService {

    /** 保存日记：当天已有则覆盖更新，没有则新建 */
    DiarySaveResult save(DiarySaveRequest request);

    /** 查某天日记，没有返回 null */
    StudyDiary getByDate(LocalDate date);

    /** 某月有日记的日期（不含正文） */
    List<StudyDiary> month(String month);

    /** 历史分页，可按正文关键字搜索 */
    PageResult<StudyDiary> page(int page, int pageSize, String keyword);

    void delete(Long id);
}
