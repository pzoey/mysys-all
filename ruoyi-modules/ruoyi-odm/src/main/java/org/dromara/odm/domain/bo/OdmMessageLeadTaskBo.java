package org.dromara.odm.domain.bo;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageLeadTask输入；审计人员由服务端确定。 */
@Data 
public class OdmMessageLeadTaskBo implements Serializable {
    @org.springframework.ai.tool.annotation.ToolParam(description="messageId", required=true)
    private Long messageId;
    @org.springframework.ai.tool.annotation.ToolParam(description="projectId", required=true)
    private Long projectId;
    @org.springframework.ai.tool.annotation.ToolParam(description="productName", required=true)
    private String productName;
    @org.springframework.ai.tool.annotation.ToolParam(description="businessType", required=true)
    private String businessType;
    @org.springframework.ai.tool.annotation.ToolParam(description="requirements", required=false)
    private String requirements;
}
