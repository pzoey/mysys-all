package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageProcessing，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_message_processing")
public class OdmMessageProcessing extends BaseEntity {
    /** processingId。 */
    @TableId("processing_id")
    private Long processingId;
    /** messageId。 */
    private Long messageId;
    /** action。 */
    private String action;
    /** operatorId。 */
    private Long operatorId;
    /** dingUserId。 */
    private String dingUserId;
    /** detail。 */
    private String detail;
}
