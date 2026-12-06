package com.smartedcation.study.service.impl;

import com.smartedcation.mapper.DeptMapper;
import com.smartedcation.mapper.EmpMapper;
import com.smartedcation.pojo.Dept;
import com.smartedcation.pojo.Emp;
import com.smartedcation.study.common.UserContext;
import com.smartedcation.study.dto.PasswordDTO;
import com.smartedcation.study.dto.ProfileUpdateDTO;
import com.smartedcation.study.dto.ProfileVo;
import com.smartedcation.study.exception.ApiException;
import com.smartedcation.study.mapper.StudyCheckinMapper;
import com.smartedcation.study.mapper.StudyTaskMapper;
import com.smartedcation.study.service.ProfileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 个人中心：复用已有 emp 用户表
 */
@Slf4j
@Service
public class ProfileServiceImpl implements ProfileService {

    @Autowired
    private EmpMapper empMapper;
    @Autowired
    private DeptMapper deptMapper;
    @Autowired
    private StudyTaskMapper studyTaskMapper;
    @Autowired
    private StudyCheckinMapper studyCheckinMapper;

    @Override
    public ProfileVo profile() {
        Long userId = UserContext.currentUserId();
        Emp emp = empMapper.getById(userId.intValue());
        if (emp == null) {
            throw ApiException.notFound("用户不存在");
        }
        ProfileVo vo = new ProfileVo();
        vo.setId(emp.getId());
        vo.setUsername(emp.getUsername());
        vo.setName(emp.getName());
        vo.setGender(emp.getGender());
        vo.setPhone(emp.getPhone());
        vo.setJob(emp.getJob());
        vo.setDeptId(emp.getDeptId());
        vo.setImage(emp.getImage());
        vo.setCreateTime(emp.getCreateTime());

        if (emp.getDeptId() != null) {
            Dept dept = deptMapper.getById(emp.getDeptId());
            if (dept != null) {
                vo.setDeptName(dept.getName());
            }
        }

        vo.setTotalTasks(studyTaskMapper.countAll(userId));
        vo.setFinishedTasks(studyTaskMapper.countFinished(userId));
        vo.setCheckinDays(studyCheckinMapper.countAll(userId));
        return vo;
    }

    @Override
    public void updateProfile(ProfileUpdateDTO dto) {
        Long userId = UserContext.currentUserId();
        Integer id = userId.intValue();

        if (dto == null) {
            throw ApiException.badRequest("参数不能为空");
        }

        String name = dto.getName() == null ? "" : dto.getName().trim();
        if (name.length() < 2 || name.length() > 10) {
            throw ApiException.badRequest("姓名长度需为2-10个字符");
        }

        String phone = dto.getPhone() == null ? "" : dto.getPhone().trim();
        if (!phone.matches("\\d{11}")) {
            throw ApiException.badRequest("请输入11位手机号");
        }
        // 手机号有唯一索引，先排掉自己再判断重复
        if (empMapper.countByPhoneExcludeId(phone, id) > 0) {
            throw ApiException.badRequest("该手机号已被其他学员使用");
        }

        if (dto.getGender() == null || (dto.getGender() != 1 && dto.getGender() != 2)) {
            throw ApiException.badRequest("性别取值非法");
        }
        if (dto.getJob() == null || dto.getJob() < 1 || dto.getJob() > 3) {
            throw ApiException.badRequest("学历取值非法");
        }
        if (dto.getDeptId() == null) {
            throw ApiException.badRequest("请选择所属学院");
        }
        if (deptMapper.getById(dto.getDeptId()) == null) {
            throw ApiException.badRequest("学院不存在");
        }

        Emp update = new Emp();
        update.setId(id);
        update.setName(name);
        update.setPhone(phone);
        update.setGender(dto.getGender());
        update.setJob(dto.getJob());
        update.setDeptId(dto.getDeptId());
        if (dto.getImage() != null && !dto.getImage().isBlank()) {
            update.setImage(dto.getImage());
        }
        update.setUpdateTime(LocalDateTime.now());
        empMapper.updateById(update);

        log.info("修改个人信息: userId={}, name={}, job={}, deptId={}", userId, name, dto.getJob(), dto.getDeptId());
    }

    @Override
    public List<Dept> colleges() {
        return deptMapper.findAll();
    }

    @Override
    public void updatePassword(PasswordDTO dto) {
        Long userId = UserContext.currentUserId();
        if (dto == null || dto.getOldPassword() == null || dto.getOldPassword().isEmpty()) {
            throw ApiException.badRequest("请输入原密码");
        }
        if (dto.getNewPassword() == null || dto.getNewPassword().length() < 6 || dto.getNewPassword().length() > 20) {
            throw ApiException.badRequest("新密码长度需为6-20个字符");
        }
        if (dto.getNewPassword().equals(dto.getOldPassword())) {
            throw ApiException.badRequest("新密码不能与原密码相同");
        }

        Emp emp = empMapper.getById(userId.intValue());
        if (emp == null) {
            throw ApiException.notFound("用户不存在");
        }
        Emp query = new Emp();
        query.setUsername(emp.getUsername());
        query.setPassword(dto.getOldPassword());
        if (empMapper.selectByUsernameAndPassword(query) == null) {
            throw ApiException.badRequest("原密码不正确");
        }

        Emp update = new Emp();
        update.setId(userId.intValue());
        update.setPassword(dto.getNewPassword());
        update.setUpdateTime(LocalDateTime.now());
        empMapper.updateById(update);
        log.info("修改密码: userId={}", userId);
    }
}
