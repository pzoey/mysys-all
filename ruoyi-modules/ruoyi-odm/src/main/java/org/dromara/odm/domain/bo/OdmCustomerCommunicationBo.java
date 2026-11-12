package org.dromara.odm.domain.bo;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 CustomerCommunication输入；审计人员由服务端确定。 */
@Data @io.github.linpeilie.annotations.AutoMapper(target=org.dromara.odm.domain.OdmCustomerCommunication.class, reverseConvertGenerate=false)
public class OdmCustomerCommunicationBo implements Serializable {
    @org.springframework.ai.tool.annotation.ToolParam(description="requestKey", required=true)
    private String requestKey;
    @org.springframework.ai.tool.annotation.ToolParam(description="customerId", required=true)
    private Long customerId;
    @org.springframework.ai.tool.annotation.ToolParam(description="contactId", required=false)
    private Long contactId;
    @org.springframework.ai.tool.annotation.ToolParam(description="communicationType", required=true)
    private String communicationType;
    @org.springframework.ai.tool.annotation.ToolParam(description="direction", required=true)
    private String direction;
    @org.springframework.ai.tool.annotation.ToolParam(description="occurredAt", required=true)
    private LocalDateTime occurredAt;
    @org.springframework.ai.tool.annotation.ToolParam(description="subject", required=true)
    private String subject;
    @org.springframework.ai.tool.annotation.ToolParam(description="content", required=true)
    private String content;
    @org.springframework.ai.tool.annotation.ToolParam(description="participantUserIds", required=false)
    private String participantUserIds;
    @org.springframework.ai.tool.annotation.ToolParam(description="nextPlan", required=false)
    private String nextPlan;
    @org.springframework.ai.tool.annotation.ToolParam(description="nextAt", required=false)
    private LocalDateTime nextAt;
    @org.springframework.ai.tool.annotation.ToolParam(description="nextOwnerId", required=false)
    private Long nextOwnerId;
    @org.springframework.ai.tool.annotation.ToolParam(description="approvalId", required=false)
    private String approvalId;
    @org.springframework.ai.tool.annotation.ToolParam(description="approvalSource", required=false)
    private String approvalSource;
    @org.springframework.ai.tool.annotation.ToolParam(description="messageIds", required=false)
    private List<Long> messageIds;
    @org.springframework.ai.tool.annotation.ToolParam(description="relatedObjects", required=false)
    private List<OdmMessageRelationBo> relatedObjects;
    @org.springframework.ai.tool.annotation.ToolParam(description="attachments", required=false)
    private List<Long> attachments;
}
