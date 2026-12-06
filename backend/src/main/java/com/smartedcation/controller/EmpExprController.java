package com.smartedcation.controller;

import com.smartedcation.pojo.Result;
import com.smartedcation.service.EmpExprService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 学习任务明细：完成 / 放弃 / 删除
 * 受 AdminInterceptor 保护（/empExprs/**），仅管理员可操作
 */
@Slf4j
@RestController
@RequestMapping("/empExprs")
public class EmpExprController {

    @Autowired
    private EmpExprService empExprService;

    /**
     * 更新状态：0学习中 / 1已学完 / 2已放弃
     */
    @PutMapping("/{id}/status")
    public Result updateStatus(@PathVariable Integer id, @RequestParam Integer status) {
        empExprService.updateStatus(id, status);
        return Result.success();
    }

    /**
     * 删除该条学习任务
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        empExprService.delete(id);
        return Result.success();
    }
}
