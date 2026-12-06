package com.smartedcation.study.mapper;

import com.smartedcation.study.pojo.StudyDiary;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 学习日记
 */
@Mapper
public interface StudyDiaryMapper {

    @Select("select * from study_diary where user_id = #{userId} and diary_date = #{date}")
    StudyDiary getByDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    @Select("select * from study_diary where id = #{id}")
    StudyDiary getById(Long id);

    @Options(useGeneratedKeys = true, keyProperty = "id")
    @Insert("insert into study_diary(user_id, diary_date, content, mood, word_count, created_at, updated_at) " +
            "values (#{userId}, #{diaryDate}, #{content}, #{mood}, #{wordCount}, now(), now())")
    void insert(StudyDiary diary);

    /**
     * 同一天再次提交：覆盖正文与状态（where 带 user_id 防越权）
     */
    @Update("update study_diary set content = #{content}, mood = #{mood}, word_count = #{wordCount}, updated_at = now() " +
            "where id = #{id} and user_id = #{userId}")
    int update(StudyDiary diary);

    /**
     * 某月日记（只取列表需要的字段，不带正文）
     */
    @Select("select id, diary_date, word_count, mood, updated_at from study_diary " +
            "where user_id = #{userId} and diary_date between #{begin} and #{end} order by diary_date asc")
    List<StudyDiary> listMonth(@Param("userId") Long userId,
                               @Param("begin") LocalDate begin,
                               @Param("end") LocalDate end);

    /**
     * 历史分页（XML 动态关键字查询）
     */
    List<StudyDiary> page(@Param("userId") Long userId, @Param("keyword") String keyword);

    @Delete("delete from study_diary where id = #{id} and user_id = #{userId}")
    int delete(@Param("id") Long id, @Param("userId") Long userId);

    @Select("select count(*) from study_diary where user_id = #{userId}")
    int countAll(@Param("userId") Long userId);
}
