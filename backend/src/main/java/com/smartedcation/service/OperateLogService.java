package com.smartedcation.service;

import com.smartedcation.pojo.PageResult;

public interface OperateLogService {

    /**
     * 分页查询操作日志
     */
    PageResult page(Integer page, Integer pageSize);
}
