package org.dromara.odm.mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.odm.domain.OdmMessageThread;
import org.dromara.odm.domain.vo.OdmMessageThreadVo;
/** D19 MessageThread持久化。 */
public interface OdmMessageThreadMapper extends BaseMapperPlus<OdmMessageThread, OdmMessageThreadVo> {
}
