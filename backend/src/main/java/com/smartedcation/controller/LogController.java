package com.smartedcation.controller;

import com.smartedcation.pojo.PageResult;
import com.smartedcation.pojo.Result;
import com.smartedcation.service.OperateLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/log")
public class LogController {

    @Autowired
    private OperateLogService operateLogService;

    /**
     * 日志信息分页查询
     */
    @GetMapping("/page")
    public Result page(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer pageSize) {
        log.info("分页查询操作日志, page={}, pageSize={}", page, pageSize);
        PageResult pageResult = operateLogService.page(page, pageSize);
        return Result.success(pageResult);
    }
}
