package com.smartedcation.pojo;

import lombok.Data;

/**
 * 注册请求参数
 */
@Data
public class RegisterDTO {

    private String username; //用户名
    private String password; //密码
    private String name; //姓名
    private Integer gender; //性别, 1:男, 2:女
    private String phone; //手机号
}
