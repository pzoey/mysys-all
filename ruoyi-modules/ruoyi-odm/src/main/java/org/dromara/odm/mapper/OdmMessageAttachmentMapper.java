package org.dromara.odm.mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.odm.domain.OdmMessageAttachment;
import org.dromara.odm.domain.vo.OdmMessageAttachmentVo;
/** D19 MessageAttachment持久化。 */
public interface OdmMessageAttachmentMapper extends BaseMapperPlus<OdmMessageAttachment, OdmMessageAttachmentVo> {
}
