package org.dromara.odm.mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.odm.domain.OdmMessageAccount;
import org.dromara.odm.domain.vo.OdmMessageAccountVo;
/** D19 MessageAccount持久化。 */
public interface OdmMessageAccountMapper extends BaseMapperPlus<OdmMessageAccount, OdmMessageAccountVo> {

    @DataPermission({@DataColumn(key="deptName",value="owner_dept_id"), @DataColumn(key="userName",value="owner_user_id")})
    default java.util.List<OdmMessageAccountVo> scopedList(com.baomidou.mybatisplus.core.conditions.Wrapper<OdmMessageAccount> query) {
        return selectVoList(query);
    }
    @DataPermission({@DataColumn(key="deptName",value="owner_dept_id"), @DataColumn(key="userName",value="owner_user_id")})
    default com.baomidou.mybatisplus.extension.plugins.pagination.Page<OdmMessageAccountVo> scopedPage(
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<OdmMessageAccount> page,
        com.baomidou.mybatisplus.core.conditions.Wrapper<OdmMessageAccount> query) {
        return selectVoPage(page, query);
    }
}
