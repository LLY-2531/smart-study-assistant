package com.smartedcation.study.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 个人中心信息
 */
@Data
public class ProfileVo {

    private Integer id;
    private String username;
    private String name;
    private Integer gender;
    private String phone;
    private Integer job; //学历
    private Integer deptId; //所属学院
    private String deptName; //学院名称
    private String image; //头像
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime; //加入时间

    private Integer totalTasks; //累计任务数
    private Integer finishedTasks; //累计完成任务数
    private Integer checkinDays; //累计打卡天数
}
