package com.smartedcation.study.mapper;

import com.smartedcation.study.pojo.AiReport;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

/**
 * AI 报告记录
 */
@Mapper
public interface AiReportMapper {

    @Options(useGeneratedKeys = true, keyProperty = "id")
    @Insert("insert into ai_report(user_id, report_type, content, report_date, requirement, model, created_at) " +
            "values (#{userId}, #{reportType}, #{content}, #{reportDate}, #{requirement}, #{model}, now())")
    void insert(AiReport report);

    @Select("select * from ai_report where id = #{id}")
    AiReport getById(Long id);

    /**
     * 历史报告（type 为空查全部，配合 PageHelper 分页）
     */
    List<AiReport> list(@Param("userId") Long userId, @Param("type") String type);

    /**
     * 最近一条某类型报告
     */
    @Select("select * from ai_report where user_id = #{userId} and report_type = #{type} order by created_at desc limit 1")
    AiReport latest(@Param("userId") Long userId, @Param("type") String type);

    /**
     * 某天某类型报告（用于避免重复生成）
     */
    @Select("select * from ai_report where user_id = #{userId} and report_type = #{type} and report_date = #{date} order by created_at desc limit 1")
    AiReport findByDate(@Param("userId") Long userId, @Param("type") String type, @Param("date") LocalDate date);

    /**
     * 覆盖当天同类型报告
     */
    @Update("update ai_report set content = #{content}, model = #{model}, requirement = #{requirement}, created_at = now() where id = #{id}")
    int updateContent(@Param("id") Long id, @Param("content") String content,
                      @Param("model") String model, @Param("requirement") String requirement);
}
