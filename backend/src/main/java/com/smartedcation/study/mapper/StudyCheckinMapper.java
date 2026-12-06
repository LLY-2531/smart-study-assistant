package com.smartedcation.study.mapper;

import com.smartedcation.study.pojo.StudyCheckin;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 每日学习打卡
 */
@Mapper
public interface StudyCheckinMapper {

    @Insert("insert into study_checkin(user_id, checkin_date, note, created_at) values (#{userId}, #{date}, #{note}, now())")
    int insert(@Param("userId") Long userId, @Param("date") LocalDate date, @Param("note") String note);

    @Select("select * from study_checkin where user_id = #{userId} and checkin_date = #{date}")
    StudyCheckin findByDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    /**
     * 区间内打卡日期
     */
    @Select("select checkin_date from study_checkin where user_id = #{userId} and checkin_date between #{begin} and #{end} order by checkin_date asc")
    List<LocalDate> datesBetween(@Param("userId") Long userId, @Param("begin") LocalDate begin, @Param("end") LocalDate end);

    /**
     * 最近 N 次打卡日期（倒序，用于计算连续天数）
     */
    @Select("select checkin_date from study_checkin where user_id = #{userId} order by checkin_date desc limit #{limit}")
    List<LocalDate> recentDates(@Param("userId") Long userId, @Param("limit") Integer limit);

    @Select("select count(*) from study_checkin where user_id = #{userId}")
    int countAll(@Param("userId") Long userId);
}
