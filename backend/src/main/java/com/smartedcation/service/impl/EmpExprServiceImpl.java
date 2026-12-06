package com.smartedcation.service.impl;

import com.smartedcation.exception.BusinessException;
import com.smartedcation.mapper.EmpExprMapper;
import com.smartedcation.pojo.EmpExpr;
import com.smartedcation.service.EmpExprService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmpExprServiceImpl implements EmpExprService {

    @Autowired
    private EmpExprMapper empExprMapper;

    @Override
    public void updateStatus(Integer id, Integer status) {
        if (status == null || (status != 0 && status != 1 && status != 2)) {
            throw new BusinessException("状态值非法，只能是 0学习中 / 1已学完 / 2已放弃");
        }
        EmpExpr expr = empExprMapper.getById(id);
        if (expr == null) {
            throw new BusinessException("学习任务不存在");
        }
        empExprMapper.updateStatus(id, status);
        log.info("更新学习任务状态: id={}, {} -> {}", id, expr.getStatus(), status);
    }

    @Override
    public void delete(Integer id) {
        EmpExpr expr = empExprMapper.getById(id);
        if (expr == null) {
            throw new BusinessException("学习任务不存在");
        }
        empExprMapper.deleteById(id);
        log.info("删除学习任务: id={}, taskName={}", id, expr.getTaskName());
    }
}
