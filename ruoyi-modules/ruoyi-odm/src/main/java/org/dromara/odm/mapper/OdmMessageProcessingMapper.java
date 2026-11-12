package org.dromara.odm.mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.odm.domain.OdmMessageProcessing;
import org.dromara.odm.domain.vo.OdmMessageProcessingVo;
/** D19 MessageProcessing持久化。 */
public interface OdmMessageProcessingMapper extends BaseMapperPlus<OdmMessageProcessing, OdmMessageProcessingVo> {
}
