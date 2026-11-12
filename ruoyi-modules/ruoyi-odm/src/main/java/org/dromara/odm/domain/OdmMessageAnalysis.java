package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageAnalysis，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_message_analysis")
public class OdmMessageAnalysis extends BaseEntity {
    /** analysisId。 */
    @TableId("analysis_id")
    private Long analysisId;
    /** messageId。 */
    private Long messageId;
    private String requestHash;
    /** summary。 */
    private String summary;
    /** extractedRequirements。 */
    private String extractedRequirements;
    /** suggestedRelations。 */
    private String suggestedRelations;
    /** confidence。 */
    private BigDecimal confidence;
    /** state。 */
    private String state;
    /** approvalSource。 */
    private String approvalSource;
    /** approvalId。 */
    private String approvalId;
    /** approvalHash。 */
    private String approvalHash;
    /** confirmedSummary。 */
    private String confirmedSummary;
    /** confirmedRequirements。 */
    private String confirmedRequirements;
    /** confirmedBy。 */
    private Long confirmedBy;
    /** confirmedDingUserId。 */
    private String confirmedDingUserId;
    /** confirmedAt。 */
    private LocalDateTime confirmedAt;
}
