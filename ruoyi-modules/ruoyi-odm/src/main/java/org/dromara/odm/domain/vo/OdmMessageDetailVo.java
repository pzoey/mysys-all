package org.dromara.odm.domain.vo;
import org.dromara.common.core.domain.PageResult;
import java.util.List;
/** 消息原文及按权限过滤的上下文。 */
public record OdmMessageDetailVo(OdmCustomerMessageVo message, List<OdmMessageParticipantVo> participants,
    List<OdmCustomerMessageVo> thread, List<OdmMessageAttachmentVo> attachments,
    List<OdmMessageRelationVo> relations, List<OdmMessageAnalysisVo> analyses,
    List<OdmMessageProcessingVo> processing, PageResult<OdmCustomerCommunicationVo> communications, OdmMessageBusinessContextVo businessContext) {}
