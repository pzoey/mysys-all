package org.dromara.odm.domain.bo;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageAnalysis输入；审计人员由服务端确定。 */
@Data @io.github.linpeilie.annotations.AutoMapper(target=org.dromara.odm.domain.OdmMessageAnalysis.class, reverseConvertGenerate=false)
public class OdmMessageAnalysisBo implements Serializable {
    @org.springframework.ai.tool.annotation.ToolParam(description="messageId", required=true)
    private Long messageId;
    @org.springframework.ai.tool.annotation.ToolParam(description="summary", required=false)
    private String summary;
    @org.springframework.ai.tool.annotation.ToolParam(description="extractedRequirements", required=false)
    private String extractedRequirements;
    @org.springframework.ai.tool.annotation.ToolParam(description="suggestedRelations", required=false)
    private String suggestedRelations;
    @org.springframework.ai.tool.annotation.ToolParam(description="confidence", required=false)
    private BigDecimal confidence;
}
