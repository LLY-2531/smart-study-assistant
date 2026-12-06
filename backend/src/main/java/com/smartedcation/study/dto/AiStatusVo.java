package com.smartedcation.study.dto;

import lombok.Data;

/**
 * 大模型接入状态（只暴露必要信息，绝不返回密钥）
 */
@Data
public class AiStatusVo {

    /** 是否已具备真实大模型调用条件（enabled 且配置了密钥） */
    private Boolean available;

    /** 当前使用的模型名 */
    private String model;
}
