package com.smartedcation.study.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 保存日记请求
 */
@Data
public class DiarySaveRequest {

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate diaryDate;

    private String content;

    private String mood;
}
