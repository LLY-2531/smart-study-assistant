package com.smartedcation.study.dto;

import com.smartedcation.study.pojo.AiReport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AI 报告列表（分页）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiReportPage {

    private Long total;
    private List<AiReport> rows;
}
