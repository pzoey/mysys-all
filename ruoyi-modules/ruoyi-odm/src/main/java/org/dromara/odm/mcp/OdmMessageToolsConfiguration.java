package org.dromara.odm.mcp;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.odm.domain.bo.*;
import org.dromara.odm.domain.vo.*;
import org.dromara.odm.service.IOdmMessageCenterService;
import org.dromara.odm.service.impl.OdmMessageCaller;
import org.dromara.system.api.DingTalkIdentityService;
import java.util.List;
/** D19 真实ODM工具；可信钉钉流程必须注入员工ID，不由模型自行生成。 */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(prefix="spring.ai.mcp.server",name="enabled",havingValue="true")
public class OdmMessageToolsConfiguration {
    @Bean
    public MethodToolCallbackProvider odmMessageTools(IOdmMessageCenterService service,DingTalkIdentityService identities) {
        return MethodToolCallbackProvider.builder().toolObjects(new MessageTools(service,identities)).build();
    }
    @RequiredArgsConstructor
    public static class MessageTools {
        private final IOdmMessageCenterService service;
        private final DingTalkIdentityService identities;
        private <T> T call(String dingUserId,String permission,java.util.function.Supplier<T> action) {
            return OdmMessageCaller.call(identities.resolve(dingUserId),dingUserId,permission,action);
        }
        @Tool(name="searchCustomerMessages",description="按条件查询有权限的客户消息，分页最多200条；不返回任意数据库数据")
        public PageResult<OdmCustomerMessageVo> searchCustomerMessages(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="query，详见D19工具Schema",required=true) OdmMessageQueryBo query, @ToolParam(description="page，详见D19工具Schema",required=true) PageQuery page) {
            return call(dingUserId,"odm:customerMessage:list",() -> service.messages(query,page));
        }
        @Tool(name="getCustomerMessageDetail",description="读取原始客户消息，保留完整原文，可附线程与附件；返回AI建议和审批确认分别存储的数据")
        public OdmMessageDetailVo getCustomerMessageDetail(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="messageId，详见D19工具Schema",required=true) Long messageId, @ToolParam(description="includeThread，详见D19工具Schema",required=true) boolean includeThread, @ToolParam(description="includeAttachments，详见D19工具Schema",required=true) boolean includeAttachments) {
            return call(dingUserId,"odm:customerMessage:query",() -> service.detail(messageId,includeThread,includeAttachments));
        }
        @Tool(name="getMessageThread",description="按线程ID或消息ID读取当前员工有权查看的消息，按接收时间、ID升序")
        public List<OdmCustomerMessageVo> getMessageThread(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="threadId，详见D19工具Schema",required=false) Long threadId, @ToolParam(description="messageId，详见D19工具Schema",required=false) Long messageId) {
            return call(dingUserId,"odm:customerMessage:query",() -> service.thread(threadId,messageId));
        }
        @Tool(name="getMessageAttachments",description="读取消息附件和文件中心预览信息；必须具备消息和文件读取权限")
        public List<OdmMessageAttachmentVo> getMessageAttachments(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="messageId，详见D19工具Schema",required=true) Long messageId) {
            return call(dingUserId,"odm:customerMessage:query",() -> service.attachments("message",messageId));
        }
        @Tool(name="getCustomerCommunicationHistory",description="查询指定客户历史沟通，支持联系人和起止时间；query.customerId必填")
        public PageResult<OdmCustomerCommunicationVo> getCustomerCommunicationHistory(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="query，详见D19工具Schema",required=true) OdmMessageQueryBo query, @ToolParam(description="page，详见D19工具Schema",required=true) PageQuery page) {
            return call(dingUserId,"odm:communication:list",() -> customerHistory(query,page));
        }
        @Tool(name="getBusinessCommunicationHistory",description="查询指定业务对象沟通，query.objectType为customer/brand/project/task且objectId必填")
        public PageResult<OdmCustomerCommunicationVo> getBusinessCommunicationHistory(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="query，详见D19工具Schema",required=true) OdmMessageQueryBo query, @ToolParam(description="page，详见D19工具Schema",required=true) PageQuery page) {
            return call(dingUserId,"odm:communication:list",() -> businessHistory(query,page));
        }
        @Tool(name="createCustomerCommunication",description="归档客户沟通；不发送消息。requestKey是员工范围内幂等键，messageIds支持多条原始消息；审批后结果携带approvalSource和approvalId")
        public OdmCustomerCommunicationVo createCustomerCommunication(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="request，详见D19工具Schema",required=true) OdmCustomerCommunicationBo request) {
            return call(dingUserId,"odm:communication:add",() -> service.createCommunication(request));
        }
        @Tool(name="updateCustomerMessageStatus",description="维护消息处理状态NEW/PROCESSING/DONE/IGNORED，可分配处理人，保存审计")
        public OdmCustomerMessageVo updateCustomerMessageStatus(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="request，详见D19工具Schema",required=true) OdmMessageStatusBo request) {
            return call(dingUserId,"odm:customerMessage:edit",() -> service.status(request));
        }
        @Tool(name="linkCustomerMessage",description="将消息正式关联至同一客户的品牌、项目、线索任务；不得把未经审批的AI建议作为事实")
        public List<OdmMessageRelationVo> linkCustomerMessage(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="messageId，详见D19工具Schema",required=true) Long messageId, @ToolParam(description="request，详见D19工具Schema",required=true) OdmMessageRelationBo request) {
            return call(dingUserId,"odm:customerMessage:link",() -> service.link(messageId,request));
        }
        @Tool(name="unlinkCustomerMessage",description="解除指定消息关联，保留历史；解除客户前必须先解除业务关联，已有沟通时禁止解除客户")
        public Boolean unlinkCustomerMessage(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="messageId，详见D19工具Schema",required=true) Long messageId, @ToolParam(description="relationId，详见D19工具Schema",required=true) Long relationId) {
            return call(dingUserId,"odm:customerMessage:link",() -> unlink(messageId,relationId));
        }
        @Tool(name="saveMessageAiAnalysis",description="保存AI原始分析和建议，不修改正式客户、项目或任务事实；confidence为0到1")
        public OdmMessageAnalysisVo saveMessageAiAnalysis(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="request，详见D19工具Schema",required=true) OdmMessageAnalysisBo request) {
            return call(dingUserId,"odm:customerMessage:analyze",() -> service.analysis(request));
        }
        @Tool(name="confirmMessageAnalysis",description="归档外部审批已通过的分析结果。必须传审批来源、编号及APPROVED，钉钉员工ID映射为审计人员；同一审批仅允许相同内容重试，不再发起审批")
        public OdmMessageAnalysisVo confirmMessageAnalysis(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="request，详见D19工具Schema",required=true) OdmMessageConfirmationBo request) {
            return call(dingUserId,"odm:customerMessage:confirm",() -> service.confirm(request));
        }
        @Tool(name="getMessageProcessingInbox",description="查询当前员工待处理消息；assigneeId默认当前系统用户，可按状态、渠道过滤")
        public PageResult<OdmCustomerMessageVo> getMessageProcessingInbox(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="query，详见D19工具Schema",required=true) OdmMessageQueryBo query, @ToolParam(description="page，详见D19工具Schema",required=true) PageQuery page) {
            return call(dingUserId,"odm:customerMessage:list",() -> inbox(query,page));
        }
        @Tool(name="createLeadTaskFromMessage",description="从已关联客户的消息在现有项目创建线索任务；调用既有业务Service，要求项目AR身份；一条原始消息只创建一条任务，重复返回原任务ID")
        public Long createLeadTaskFromMessage(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="request，详见D19工具Schema",required=true) OdmMessageLeadTaskBo request) {
            return call(dingUserId,"odm:task:add",() -> service.createLeadTask(request));
        }
        @Tool(name="getMessageSyncStatus",description="读取指定有权限渠道账户最近最多200条同步日志及失败摘要，不连接或测试生产邮箱")
        public List<OdmMessageSyncVo> getMessageSyncStatus(@ToolParam(description="可信钉钉流程自动注入的员工userid，不接受模型猜测") String dingUserId,
            @ToolParam(description="channelAccountId，详见D19工具Schema",required=true) Long channelAccountId, @ToolParam(description="startTime，详见D19工具Schema",required=false) java.time.LocalDateTime startTime, @ToolParam(description="endTime，详见D19工具Schema",required=false) java.time.LocalDateTime endTime) {
            return call(dingUserId,"odm:messageAccount:list",() -> service.syncStatus(channelAccountId,startTime,endTime));
        }
        private Boolean unlink(Long mid,Long rid){service.unlink(mid,rid);return true;}
        private PageResult<OdmCustomerMessageVo> inbox(OdmMessageQueryBo q,PageQuery p){
            if(q.getAssigneeId()==null)q.setAssigneeId(LoginHelper.getUserId());
            if(q.getStatus()==null)q.setStatus("NEW");return service.messages(q,p);
        }
        private PageResult<OdmCustomerCommunicationVo> customerHistory(OdmMessageQueryBo q,PageQuery p){
            if(q.getCustomerId()==null)throw new ServiceException("customerId必填");return service.communications(q,p);
        }
        private PageResult<OdmCustomerCommunicationVo> businessHistory(OdmMessageQueryBo q,PageQuery p){
            if(q.getObjectType()==null||q.getObjectId()==null)throw new ServiceException("objectType及objectId必填");return service.communications(q,p);
        }
    }
}
