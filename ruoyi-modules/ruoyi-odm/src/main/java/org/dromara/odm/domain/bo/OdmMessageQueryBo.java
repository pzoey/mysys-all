package org.dromara.odm.domain.bo;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageQuery输入；审计人员由服务端确定。 */
@Data 
public class OdmMessageQueryBo implements Serializable {
    @org.springframework.ai.tool.annotation.ToolParam(description="keyword", required=false)
    private String keyword;
    @org.springframework.ai.tool.annotation.ToolParam(description="customerId", required=false)
    private Long customerId;
    @org.springframework.ai.tool.annotation.ToolParam(description="contactId", required=false)
    private Long contactId;
    @org.springframework.ai.tool.annotation.ToolParam(description="channel", required=false)
    private String channel;
    @org.springframework.ai.tool.annotation.ToolParam(description="status", required=false)
    private String status;
    @org.springframework.ai.tool.annotation.ToolParam(description="assigneeId", required=false)
    private Long assigneeId;
    @org.springframework.ai.tool.annotation.ToolParam(description="startTime", required=false)
    private LocalDateTime startTime;
    @org.springframework.ai.tool.annotation.ToolParam(description="endTime", required=false)
    private LocalDateTime endTime;
    @org.springframework.ai.tool.annotation.ToolParam(description="objectType", required=false)
    private String objectType;
    @org.springframework.ai.tool.annotation.ToolParam(description="objectId", required=false)
    private Long objectId;
    @org.springframework.ai.tool.annotation.ToolParam(description="messageId", required=false)
    private Long messageId;
    @org.springframework.ai.tool.annotation.ToolParam(description="threadId", required=false)
    private Long threadId;
    @org.springframework.ai.tool.annotation.ToolParam(description="channelAccountId", required=false)
    private Long channelAccountId;
}
