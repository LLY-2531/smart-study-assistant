package com.smartedcation.pojo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Emp {
    private Integer id; //ID,主键
    private String username; //用户名
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) //只接收前端传来的密码, 不在接口响应中输出
    private String password; //密码
    private String name; //姓名
    private String role; //角色: ADMIN 管理员 / USER 普通用户
    private Integer gender; //性别, 1:男, 2:女
    private String phone; //手机号
    private Integer job; //学历, 1:本科生, 2:研究生, 3:博士研究生
    private String image; //头像
    private Integer deptId; //所属学院ID
    private LocalDateTime createTime; //创建时间
    private LocalDateTime updateTime; //修改时间

    //封装部门名称
    private String deptName;
    //封装工作经历信息
    private List<EmpExpr> exprList;
}
