package com.smartedcation.mapper;

import com.smartedcation.pojo.OperateLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OperateLogMapper {

    //插入日志数据
    @Insert("insert into operate_log (operate_emp_id, operate_time, class_name, method_name, method_params, return_value, cost_time) " +
            "values (#{operateEmpId}, #{operateTime}, #{className}, #{methodName}, #{methodParams}, #{returnValue}, #{costTime});")
    public void insert(OperateLog log);

    //查询日志列表(关联emp表查询操作人姓名), 按操作时间倒序
    @Select("select ol.*, e.name as operate_emp_name " +
            "from operate_log ol left join emp e on ol.operate_emp_id = e.id " +
            "order by ol.operate_time desc, ol.id desc")
    public List<OperateLog> list();

}
