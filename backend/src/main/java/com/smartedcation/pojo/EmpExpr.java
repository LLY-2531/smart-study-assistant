package com.smartedcation.pojo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 学习任务明细（原「工作经历」，一个学生可有多条）
 */
@Data
public class EmpExpr {
    private Integer id; //ID
    private Integer empId; //学生ID
    private Long taskId; //关联 study_task.id（由学习任务同步而来，可为空）
    private LocalDate begin; //开始学习时间
    private LocalDate end; //结束时间
    private String taskName; //学习任务名称
    private Integer status; //0学习中 1已学完 2已放弃
}
