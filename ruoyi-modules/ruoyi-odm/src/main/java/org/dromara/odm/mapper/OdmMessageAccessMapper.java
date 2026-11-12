package org.dromara.odm.mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
/** 消息关联对象权限检查，使用现有角色数据范围，不提供动态表名。 */
public interface OdmMessageAccessMapper {
    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    @Select("SELECT count(*) FROM odm_customer WHERE customer_id=#{id} AND del_flag='0'")
    long customer(@Param("id") Long id);
    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    @Select("SELECT count(*) FROM odm_brand WHERE brand_id=#{id} AND del_flag='0'")
    long brand(@Param("id") Long id);
    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    @Select("SELECT count(*) FROM odm_project WHERE project_id=#{id} AND del_flag='0'")
    long project(@Param("id") Long id);
    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    @Select("SELECT count(*) FROM odm_task WHERE task_id=#{id} AND del_flag='0'")
    long task(@Param("id") Long id);
    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    @Select("SELECT count(*) FROM sys_oss WHERE oss_id=#{id}")
    long file(@Param("id") Long id);
    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    @Select("SELECT * FROM odm_project WHERE customer_id=#{id} AND del_flag='0' ORDER BY project_id DESC LIMIT 100")
    java.util.List<org.dromara.odm.domain.vo.OdmProjectVo> recentProjects(@Param("id") Long id);
}


