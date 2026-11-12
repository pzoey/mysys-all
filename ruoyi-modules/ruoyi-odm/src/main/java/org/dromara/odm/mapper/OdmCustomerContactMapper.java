package org.dromara.odm.mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.odm.domain.OdmCustomerContact;
import org.dromara.odm.domain.vo.OdmCustomerContactVo;
/** D19 CustomerContact持久化。 */
public interface OdmCustomerContactMapper extends BaseMapperPlus<OdmCustomerContact, OdmCustomerContactVo> {

    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    default java.util.List<OdmCustomerContactVo> scopedList(com.baomidou.mybatisplus.core.conditions.Wrapper<OdmCustomerContact> query) {
        return selectVoList(query);
    }
    @DataPermission({@DataColumn(key="deptName",value="create_dept"), @DataColumn(key="userName",value="create_by")})
    default com.baomidou.mybatisplus.extension.plugins.pagination.Page<OdmCustomerContactVo> scopedPage(
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<OdmCustomerContact> page,
        com.baomidou.mybatisplus.core.conditions.Wrapper<OdmCustomerContact> query) {
        return selectVoPage(page, query);
    }
}
