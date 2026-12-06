package com.smartedcation.mapper;

import com.smartedcation.pojo.EmpExpr;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 学习任务明细（原 emp_expr 工作经历）
 */
@Mapper
public interface EmpExprMapper {
    /**
     * 批量保存学生的学习任务
     */
    void insertBatch(List<EmpExpr> exprList);

    /**
     * 根据学生ID批量删除学习任务
     */
    void deleteByEmpIds(List<Integer> empIds);

    /**
     * 更新单条学习任务状态：0学习中 1已学完 2已放弃
     */
    int updateStatus(@Param("id") Integer id, @Param("status") Integer status);

    /**
     * 删除单条学习任务
     */
    int deleteById(@Param("id") Integer id);

    EmpExpr getById(@Param("id") Integer id);

    // ==================== 学习任务同步 ====================

    /** 单条新增 */
    int insertOne(EmpExpr expr);

    /** 按关联任务ID查询 */
    EmpExpr getByTaskId(@Param("taskId") Long taskId);

    /** 任务内容变化时同步（标题/日期/状态） */
    int updateByTaskId(EmpExpr expr);

    /** 任务状态变化时同步 */
    int updateStatusByTaskId(@Param("taskId") Long taskId, @Param("status") Integer status);

    int deleteByTaskId(@Param("taskId") Long taskId);

    int deleteByTaskIds(@Param("taskIds") List<Long> taskIds);
}
