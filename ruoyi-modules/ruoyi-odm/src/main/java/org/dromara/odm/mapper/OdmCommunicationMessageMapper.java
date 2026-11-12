package org.dromara.odm.mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.odm.domain.OdmCommunicationMessage;
import org.dromara.odm.domain.vo.OdmCommunicationMessageVo;
/** D19 CommunicationMessage持久化。 */
public interface OdmCommunicationMessageMapper extends BaseMapperPlus<OdmCommunicationMessage, OdmCommunicationMessageVo> {
}
