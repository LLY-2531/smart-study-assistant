package com.smartedcation.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.smartedcation.exception.BusinessException;
import com.smartedcation.mapper.EmpExprMapper;
import com.smartedcation.mapper.EmpMapper;
import com.smartedcation.pojo.*;
import com.smartedcation.service.EmpLogService;
import com.smartedcation.service.EmpService;
import com.smartedcation.utils.JwtUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class EmpServiceImpl implements EmpService {

    @Autowired
    private EmpMapper empMapper;
    @Autowired
    private EmpExprMapper empExprMapper;
    @Autowired
    private EmpLogService empLogService;

    @Override
    public PageResult<Emp> page(EmpQueryParam empQueryParam) {
        //1. 设置分页参数(PageHelper)
        PageHelper.startPage(empQueryParam.getPage(), empQueryParam.getPageSize());

        //2. 执行查询
        List<Emp> empList = empMapper.list(empQueryParam);

        //3. 解析查询结果, 并封装
        Page<Emp> p = (Page<Emp>) empList;
        return new PageResult<Emp>(p.getTotal(), p.getResult());
    }

    @Transactional(rollbackFor = {Exception.class}) //事务管理 - 默认出现运行时异常RuntimeException才会回滚
    @Override
    public void save(Emp emp) throws Exception {
        try {
            //1. 保存员工基本信息
            //前端新增员工时未录入密码, 统一设置初始密码, 否则password字段无值会导致插入失败
            if (emp.getPassword() == null || emp.getPassword().isEmpty()) {
                emp.setPassword("123456");
            }
            emp.setCreateTime(LocalDateTime.now());
            emp.setUpdateTime(LocalDateTime.now());
            empMapper.insert(emp);

            //2. 保存员工工作经历信息
            List<EmpExpr> exprList = emp.getExprList();
            if(!CollectionUtils.isEmpty(exprList)){
                //遍历集合, 为empId赋值
                exprList.forEach(empExpr -> {
                    empExpr.setEmpId(emp.getId());
                });
                empExprMapper.insertBatch(exprList);
            }
        } finally {
            //记录操作日志
            EmpLog empLog = new EmpLog(null, LocalDateTime.now(), "新增员工:" + emp);
            empLogService.insertLog(empLog);
        }
    }

    @Transactional(rollbackFor = {Exception.class})
    @Override
    public void delete(List<Integer> ids) {
        //1. 批量删除员工基本信息
        empMapper.deleteByIds(ids);

        //2. 批量删除员工的工作经历信息
        empExprMapper.deleteByEmpIds(ids);
    }

    @Override
    public Emp getInfo(Integer id) {
        return empMapper.getById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void update(Emp emp) {
        //1. 根据ID修改员工的基本信息
        emp.setUpdateTime(LocalDateTime.now());
        empMapper.updateById(emp);

        //2. 根据ID修改员工的工作经历信息
        //2.1 先根据员工ID删除原有的工作经历
        empExprMapper.deleteByEmpIds(Arrays.asList(emp.getId()));

        //2.2 再添加这个员工新的工作经历
        List<EmpExpr> exprList = emp.getExprList();
        if(!CollectionUtils.isEmpty(exprList)){
            exprList.forEach(empExpr -> empExpr.setEmpId(emp.getId()));
            empExprMapper.insertBatch(exprList);
        }
    }

    @Override
    public List<Emp> list() {
        return empMapper.findAll();
    }

    @Override
    public LoginInfo login(Emp emp) {
        //1. 调用mapper接口, 根据用户名和密码查询员工信息
        Emp e = empMapper.selectByUsernameAndPassword(emp);

        //2. 判断: 判断是否存在这个员工, 如果存在, 组装登录成功信息
        if(e != null){
            log.info("登录成功, 员工信息: {}", e);
            //生成JWT令牌
            Map<String, Object> claims = new HashMap<>();
            claims.put("id", e.getId());
            claims.put("username", e.getUsername());
            claims.put("role", e.getRole() == null ? "USER" : e.getRole());
            String jwt = JwtUtils.generateToken(claims);

            return new LoginInfo(e.getId(), e.getUsername(), e.getName(), e.getRole(), jwt);
        }

        //3. 不存在, 返回null
        return null;
    }

    @Override
    public void register(RegisterDTO registerDTO) {
        //1. 参数基础校验(前端已校验, 后端再兜底一次, 防止绕过页面直接调接口)
        String username = trim(registerDTO.getUsername());
        String password = trim(registerDTO.getPassword());
        String name = trim(registerDTO.getName());
        String phone = trim(registerDTO.getPhone());

        if (isBlank(username) || username.length() < 2 || username.length() > 20) {
            throw new BusinessException("用户名长度需为2-20个字符");
        }
        if (isBlank(password) || password.length() < 6 || password.length() > 20) {
            throw new BusinessException("密码长度需为6-20个字符");
        }
        if (isBlank(name) || name.length() < 2 || name.length() > 10) {
            throw new BusinessException("姓名长度需为2-10个字符");
        }
        if (registerDTO.getGender() == null
                || (registerDTO.getGender() != 1 && registerDTO.getGender() != 2)) {
            throw new BusinessException("请选择性别");
        }
        if (isBlank(phone) || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException("请输入有效的手机号");
        }

        //2. 校验用户名、手机号是否已被占用(数据库中均为唯一索引)
        if (empMapper.countByUsername(username) > 0) {
            throw new BusinessException("用户名已存在, 请更换");
        }
        if (empMapper.countByPhone(phone) > 0) {
            throw new BusinessException("该手机号已被注册");
        }

        //3. 保存注册信息
        Emp emp = new Emp();
        emp.setUsername(username);
        emp.setPassword(password);
        emp.setName(name);
        emp.setGender(registerDTO.getGender());
        emp.setPhone(phone);
        //注册用户默认学历为本科生，学院由管理员后续分配
        emp.setJob(1);
        emp.setCreateTime(LocalDateTime.now());
        emp.setUpdateTime(LocalDateTime.now());
        empMapper.insert(emp);

        log.info("员工注册成功, 用户名: {}, 员工ID: {}", username, emp.getId());
    }

    private boolean isBlank(String str) {
        return str == null || str.isEmpty();
    }

    private String trim(String str) {
        return str == null ? null : str.trim();
    }
}
