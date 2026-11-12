package org.dromara.odm.domain.bo;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageConfirmation输入；审计人员由服务端确定。 */
@Data 
public class OdmMessageConfirmationBo implements Serializable {
    @org.springframework.ai.tool.annotation.ToolParam(description="analysisId", required=true)
    private Long analysisId;
    @org.springframework.ai.tool.annotation.ToolParam(description="approvalSource", required=true)
    private String approvalSource;
    @org.springframework.ai.tool.annotation.ToolParam(description="approvalId", required=true)
    private String approvalId;
    @org.springframework.ai.tool.annotation.ToolParam(description="approvalResult", required=true)
    private String approvalResult;
    @org.springframework.ai.tool.annotation.ToolParam(description="confirmedSummary", required=false)
    private String confirmedSummary;
    @org.springframework.ai.tool.annotation.ToolParam(description="confirmedRequirements", required=false)
    private String confirmedRequirements;
    @org.springframework.ai.tool.annotation.ToolParam(description="confirmedRelations", required=false)
    private OdmMessageRelationBo confirmedRelations;
}
