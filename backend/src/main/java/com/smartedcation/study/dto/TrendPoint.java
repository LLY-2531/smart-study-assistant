package com.smartedcation.study.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 近 N 天完成趋势
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrendPoint {

    private String date; //yyyy-MM-dd
    private Integer total;
    private Integer finished;
    private Double rate;
}
