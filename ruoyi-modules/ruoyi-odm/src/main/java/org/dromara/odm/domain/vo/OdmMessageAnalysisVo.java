package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmMessageAnalysis;
/** D19 MessageAnalysis展示数据。 */
@Data @AutoMapper(target = OdmMessageAnalysis.class)
public class OdmMessageAnalysisVo implements Serializable {
    private Long analysisId;
    private Long messageId;
    private String requestHash;
    private String summary;
    private String extractedRequirements;
    private String suggestedRelations;
    private BigDecimal confidence;
    private String state;
    private String approvalSource;
    private String approvalId;
    private String approvalHash;
    private String confirmedSummary;
    private String confirmedRequirements;
    private Long confirmedBy;
    private String confirmedDingUserId;
    private LocalDateTime confirmedAt; 
    private LocalDateTime createTime;
}
