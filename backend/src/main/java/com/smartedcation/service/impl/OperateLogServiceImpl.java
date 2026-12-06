package com.smartedcation.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.smartedcation.mapper.OperateLogMapper;
import com.smartedcation.pojo.OperateLog;
import com.smartedcation.pojo.PageResult;
import com.smartedcation.service.OperateLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class OperateLogServiceImpl implements OperateLogService {

    @Autowired
    private OperateLogMapper operateLogMapper;

    @Override
    public PageResult page(Integer page, Integer pageSize) {
        //1. 设置分页参数
        PageHelper.startPage(page, pageSize);

        //2. 执行查询
        List<OperateLog> logList = operateLogMapper.list();

        //3. 封装分页结果
        Page<OperateLog> p = (Page<OperateLog>) logList;
        return new PageResult(p.getTotal(), p.getResult());
    }
}
