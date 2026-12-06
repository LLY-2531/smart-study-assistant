package com.smartedcation.mapper;

import com.smartedcation.pojo.Emp;
import com.smartedcation.pojo.EmpQueryParam;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

/**
 * 员工信息
 */
@Mapper
public interface EmpMapper {

    /**
     * 条件查询员工信息
     */
    public List<Emp> list(EmpQueryParam empQueryParam);

    /**
     * 新增员工基本信息
     */
    @Options(useGeneratedKeys = true, keyProperty = "id") //获取到生成的主键 -- 主键返回
    @Insert("insert into emp(username, password, name, gender, phone, job, image, dept_id, create_time, update_time)" +
            " values (#{username}, #{password}, #{name}, #{gender},#{phone},#{job},#{image},#{deptId},#{createTime},#{updateTime})")
    void insert(Emp emp);

    /**
     * 根据ID批量删除员工的基本信息
     */
    void deleteByIds(List<Integer> ids);

    /**
     * 根据ID查询员工信息以及工作经历信息
     */
    Emp getById(Integer id);

    /**
     * 根据ID更新员工基本信息
     */
    void updateById(Emp emp);

    /**
     * 统计员工职位人数
     */
    @MapKey("pos")
    List<Map<String, Object>> countEmpJobData();

    /**
     * 统计员工性别人数
     */
    @MapKey("name")
    List<Map<String, Object>> countEmpGenderData();

    /**
     * 查询全部员工
     */
    @Select("select id, username, password, name, gender, phone, job, image, dept_id, create_time, update_time from emp")
    List<Emp> findAll();

    /**
     * 根据部门id查询员工人数
     */
    @Select("select count(*) from emp where dept_id = #{deptId}")
    Integer countByDeptId(Integer deptId);

    /**
     * 根据用户名和密码查询员工信息
     */
    @Select("select id, username, name, role from emp where username = #{username} and password = #{password}")
    Emp selectByUsernameAndPassword(Emp emp);

    /**
     * 根据用户名统计员工数量(注册时校验用户名是否重复)
     */
    @Select("select count(*) from emp where username = #{username}")
    int countByUsername(String username);

    /**
     * 手机号唯一性校验（排除自己）
     */
    @Select("select count(*) from emp where phone = #{phone} and id != #{id}")
    int countByPhoneExcludeId(@Param("phone") String phone, @Param("id") Integer id);

    /**
     * 根据手机号统计员工数量(注册时校验手机号是否重复)
     */
    @Select("select count(*) from emp where phone = #{phone}")
    int countByPhone(String phone);
}
