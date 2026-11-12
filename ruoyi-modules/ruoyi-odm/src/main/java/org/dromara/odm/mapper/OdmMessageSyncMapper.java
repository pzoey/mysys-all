package org.dromara.odm.mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.odm.domain.OdmMessageSync;
import org.dromara.odm.domain.vo.OdmMessageSyncVo;
/** D19 MessageSync持久化。 */
public interface OdmMessageSyncMapper extends BaseMapperPlus<OdmMessageSync, OdmMessageSyncVo> {
}
