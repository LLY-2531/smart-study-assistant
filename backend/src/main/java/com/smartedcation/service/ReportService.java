package com.smartedcation.service;

import com.smartedcation.pojo.JobOption;

import java.util.List;
import java.util.Map;

public interface ReportService {
    /**
     * 统计学员的学历分布
     */
    JobOption getEmpJobData();

    /**
     * 统计学员的性别人数
     */
    List<Map<String, Object>> getEmpGenderData();
}
