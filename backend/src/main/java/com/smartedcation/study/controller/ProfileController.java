package com.smartedcation.study.controller;

import com.smartedcation.pojo.Dept;
import com.smartedcation.study.common.ApiResult;
import com.smartedcation.study.dto.PasswordDTO;
import com.smartedcation.study.dto.ProfileUpdateDTO;
import com.smartedcation.study.dto.ProfileVo;
import com.smartedcation.study.service.ProfileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 个人中心
 */
@Slf4j
@RestController
@RequestMapping("/user")
public class ProfileController {

    @Autowired
    private ProfileService profileService;

    @GetMapping("/profile")
    public ApiResult<ProfileVo> profile() {
        return ApiResult.ok(profileService.profile());
    }

    /**
     * 修改信息：姓名 / 性别 / 手机号 / 学历 / 学院 / 头像（与学员管理编辑一致）
     */
    @PutMapping("/profile")
    public ApiResult<Void> updateProfile(@RequestBody ProfileUpdateDTO dto) {
        profileService.updateProfile(dto);
        return ApiResult.ok();
    }

    /**
     * 学院下拉（个人中心用，普通用户可访问）
     */
    @GetMapping("/colleges")
    public ApiResult<List<Dept>> colleges() {
        return ApiResult.ok(profileService.colleges());
    }

    /**
     * 修改密码
     */
    @PutMapping("/password")
    public ApiResult<Void> updatePassword(@RequestBody PasswordDTO dto) {
        profileService.updatePassword(dto);
        return ApiResult.ok();
    }
}
