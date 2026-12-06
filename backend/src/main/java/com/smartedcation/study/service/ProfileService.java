package com.smartedcation.study.service;

import com.smartedcation.study.dto.PasswordDTO;
import com.smartedcation.study.dto.ProfileUpdateDTO;
import com.smartedcation.study.dto.ProfileVo;
import com.smartedcation.pojo.Dept;

import java.util.List;

/**
 * 个人中心服务（复用已有 emp 用户表）
 */
public interface ProfileService {

    ProfileVo profile();

    /** 修改个人信息：姓名 / 性别 / 手机号 / 学历 / 学院 / 头像 */
    void updateProfile(ProfileUpdateDTO dto);

    /** 可选学院列表（个人中心下拉用，普通用户也能访问） */
    List<Dept> colleges();

    void updatePassword(PasswordDTO dto);
}
