package com.smartedcation.study.mapper;

import com.smartedcation.study.dto.TaskQuery;
import com.smartedcation.study.dto.TaskStats;
import com.smartedcation.study.dto.TrendPoint;
import com.smartedcation.study.pojo.StudyTask;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 学习任务
 */
@Mapper
public interface StudyTaskMapper {

    /**
     * 新增任务
     */
    @Options(useGeneratedKeys = true, keyProperty = "id")
    @Insert("insert into study_task(user_id, title, description, task_date, status, category, plan_hours, deadline, source, created_at, updated_at) " +
            "values (#{userId}, #{title}, #{description}, #{taskDate}, #{status}, #{category}, #{planHours}, #{deadline}, #{source}, now(), now())")
    void insert(StudyTask task);

    /**
     * 批量新增(AI 规划落地)
     */
    void insertBatch(@Param("list") List<StudyTask> list);

    /**
     * 根据ID查询(不校验归属，调用方需自行校验)
     */
    @Select("select * from study_task where id = #{id}")
    StudyTask getById(Long id);

    /**
     * 动态更新，where 带 user_id 防止越权
     */
    int update(StudyTask task);

    /**
     * 更新状态
     */
    @Update("update study_task set status = #{status}, updated_at = now() where id = #{id} and user_id = #{userId}")
    int updateStatus(@Param("id") Long id, @Param("userId") Long userId, @Param("status") Integer status);

    /**
     * 删除单个任务
     */
    @Delete("delete from study_task where id = #{id} and user_id = #{userId}")
    int deleteById(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 批量删除
     */
    int deleteBatch(@Param("ids") List<Long> ids, @Param("userId") Long userId);

    /**
     * 条件分页查询
     */
    List<StudyTask> list(@Param("q") TaskQuery query, @Param("userId") Long userId);

    /**
     * 某天的全部任务
     */
    @Select("select * from study_task where user_id = #{userId} and task_date = #{date} order by status asc, id asc")
    List<StudyTask> listByDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    /**
     * 某天未完成的任务
     */
    @Select("select * from study_task where user_id = #{userId} and task_date = #{date} and status = 0 order by id asc")
    List<StudyTask> listUnfinished(@Param("userId") Long userId, @Param("date") LocalDate date);

    /**
     * 某天的任务指标
     */
    @Select("select count(*) as total, " +
            "coalesce(sum(case when status = 1 then 1 else 0 end), 0) as finished, " +
            "coalesce(sum(case when status = 2 then 1 else 0 end), 0) as abandoned, " +
            "coalesce(sum(case when status = 0 then 1 else 0 end), 0) as pending, " +
            "coalesce(sum(plan_hours), 0) as planHours, " +
            "coalesce(sum(case when status = 1 then plan_hours else 0 end), 0) as finishedHours " +
            "from study_task where user_id = #{userId} and task_date = #{date}")
    TaskStats statsByDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    /**
     * 近 N 天任务趋势
     */
    @Select("select date_format(task_date, '%Y-%m-%d') as date, count(*) as total, " +
            "coalesce(sum(case when status = 1 then 1 else 0 end), 0) as finished " +
            "from study_task where user_id = #{userId} and task_date between #{begin} and #{end} " +
            "group by task_date order by task_date asc")
    List<TrendPoint> trend(@Param("userId") Long userId, @Param("begin") LocalDate begin, @Param("end") LocalDate end);

    /**
     * 用户常学分类偏好(近 N 天)
     */
    @Select("select category, count(*) as cnt from study_task " +
            "where user_id = #{userId} and category is not null and category != '' and task_date >= #{begin} " +
            "group by category order by cnt desc limit 5")
    List<Map<String, Object>> categoryStat(@Param("userId") Long userId, @Param("begin") LocalDate begin);

    /**
     * 累计任务数 / 完成任务数
     */
    @Select("select count(*) from study_task where user_id = #{userId}")
    int countAll(@Param("userId") Long userId);

    @Select("select count(*) from study_task where user_id = #{userId} and status = 1")
    int countFinished(@Param("userId") Long userId);
}
