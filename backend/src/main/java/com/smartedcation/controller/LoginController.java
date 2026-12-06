package com.smartedcation.controller;

import com.smartedcation.pojo.Emp;
import com.smartedcation.pojo.LoginInfo;
import com.smartedcation.pojo.RegisterDTO;
import com.smartedcation.pojo.Result;
import com.smartedcation.service.EmpService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录/注册 Controller
 */
@Slf4j
@RestController
public class LoginController {

    @Autowired
    private EmpService empService;

    /**
     * 登录
     */
    @PostMapping("/login")
    public Result login(@RequestBody Emp emp){
        log.info("登录: {}", emp);
        LoginInfo info =  empService.login(emp);
        if (info != null){
            return Result.success(info);
        }
        return Result.error("用户名或密码错误");
    }

    /**
     * 注册
     */
    @PostMapping("/register")
    public Result register(@RequestBody RegisterDTO registerDTO){
        log.info("注册: 用户名={}, 姓名={}", registerDTO.getUsername(), registerDTO.getName());
        empService.register(registerDTO);
        return Result.success();
    }

}
