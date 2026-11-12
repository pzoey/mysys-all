package org.dromara.odm.mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.odm.domain.OdmCustomerMessage;
import org.dromara.odm.domain.vo.OdmCustomerMessageVo;
/** D19 CustomerMessage持久化。 */
public interface OdmCustomerMessageMapper extends BaseMapperPlus<OdmCustomerMessage, OdmCustomerMessageVo> {

    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    default java.util.List<OdmCustomerMessageVo> scopedList(com.baomidou.mybatisplus.core.conditions.Wrapper<OdmCustomerMessage> query) {
        return selectVoList(query);
    }
    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    default com.baomidou.mybatisplus.extension.plugins.pagination.Page<OdmCustomerMessageVo> scopedPage(
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<OdmCustomerMessage> page,
        com.baomidou.mybatisplus.core.conditions.Wrapper<OdmCustomerMessage> query) {
        return selectVoPage(page, query);
    }
}
