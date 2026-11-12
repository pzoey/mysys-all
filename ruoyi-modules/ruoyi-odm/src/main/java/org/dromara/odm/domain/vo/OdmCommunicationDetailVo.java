package org.dromara.odm.domain.vo;
import java.util.List;
/** 完整沟通和可追溯原始消息。 */
public record OdmCommunicationDetailVo(OdmCustomerCommunicationVo communication,
    List<OdmCustomerMessageVo> messages, List<OdmMessageRelationVo> relations, List<OdmMessageAttachmentVo> attachments) {}
