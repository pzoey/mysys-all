package org.dromara.odm.domain.bo;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageStatus输入；审计人员由服务端确定。 */
@Data 
public class OdmMessageStatusBo implements Serializable {
    @org.springframework.ai.tool.annotation.ToolParam(description="messageId", required=true)
    private Long messageId;
    @org.springframework.ai.tool.annotation.ToolParam(description="status", required=true)
    private String status;
    @org.springframework.ai.tool.annotation.ToolParam(description="operatorComment", required=false)
    private String operatorComment;
    @org.springframework.ai.tool.annotation.ToolParam(description="assigneeId", required=false)
    private Long assigneeId;
}
