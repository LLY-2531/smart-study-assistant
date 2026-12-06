package com.smartedcation.study.dto;

import com.smartedcation.study.pojo.StudyDiary;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 保存日记结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiarySaveResult {

    private Long id;

    /** true=当天首次写入，false=覆盖更新 */
    private Boolean created;

    private StudyDiary diary;
}
