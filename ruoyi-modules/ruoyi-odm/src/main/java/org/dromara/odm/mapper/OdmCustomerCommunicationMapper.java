package org.dromara.odm.mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.odm.domain.OdmCustomerCommunication;
import org.dromara.odm.domain.vo.OdmCustomerCommunicationVo;
/** D19 CustomerCommunication持久化。 */
public interface OdmCustomerCommunicationMapper extends BaseMapperPlus<OdmCustomerCommunication, OdmCustomerCommunicationVo> {

    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    default java.util.List<OdmCustomerCommunicationVo> scopedList(com.baomidou.mybatisplus.core.conditions.Wrapper<OdmCustomerCommunication> query) {
        return selectVoList(query);
    }
    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    default com.baomidou.mybatisplus.extension.plugins.pagination.Page<OdmCustomerCommunicationVo> scopedPage(
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<OdmCustomerCommunication> page,
        com.baomidou.mybatisplus.core.conditions.Wrapper<OdmCustomerCommunication> query) {
        return selectVoPage(page, query);
    }
}
