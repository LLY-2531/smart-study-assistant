package com.smartedcation.study.dto;

import lombok.Data;

/**
 * 个人中心修改信息（字段与学员管理编辑保持一致）
 */
@Data
public class ProfileUpdateDTO {

    private String name; //姓名
    private Integer gender; //性别 1男 2女
    private String phone; //手机号
    private Integer job; //学历 1本科生 2研究生 3博士研究生
    private Integer deptId; //所属学院
    private String image; //头像URL
}
