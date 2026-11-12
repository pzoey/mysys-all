package org.dromara.odm.service;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.*;
import org.dromara.odm.domain.vo.*;
import java.util.List;
/** D19 Web 与 MCP 共用业务入口。 */
public interface IOdmMessageCenterService {
    PageResult<OdmCustomerMessageVo> messages(OdmMessageQueryBo query, PageQuery page);
    OdmCustomerMessageVo message(Long id);
    OdmMessageDetailVo detail(Long id, boolean thread, boolean attachments);
    List<OdmCustomerMessageVo> thread(Long threadId, Long messageId);
    List<OdmMessageAttachmentVo> attachments(String sourceType, Long sourceId);
    List<OdmMessageRelationVo> link(Long messageId, OdmMessageRelationBo request);
    void unlink(Long messageId, Long relationId);
    OdmCustomerMessageVo status(OdmMessageStatusBo request);
    OdmMessageAnalysisVo analysis(OdmMessageAnalysisBo request);
    OdmMessageAnalysisVo confirm(OdmMessageConfirmationBo request);
    PageResult<OdmCustomerCommunicationVo> communications(OdmMessageQueryBo query, PageQuery page);
    OdmCommunicationDetailVo communication(Long id);
    OdmCustomerCommunicationVo createCommunication(OdmCustomerCommunicationBo request);
    OdmCustomerContactVo saveContact(OdmCustomerContactBo request);
    List<OdmCustomerContactVo> contacts(Long customerId);
    OdmMessageAccountVo saveAccount(OdmMessageAccountBo request);
    List<OdmMessageAccountVo> accounts();
    List<OdmMessageSyncVo> syncStatus(Long accountId, java.time.LocalDateTime start, java.time.LocalDateTime end);
    Long createLeadTask(OdmMessageLeadTaskBo request);
    void assertFileAccess(Long ossId);
    void assertSourceAccess(String sourceType, Long sourceId, String permission);
    void addAttachment(String sourceType, Long sourceId, Long ossId);
    void removeAttachment(String sourceType, Long sourceId, Long fileId);
}
