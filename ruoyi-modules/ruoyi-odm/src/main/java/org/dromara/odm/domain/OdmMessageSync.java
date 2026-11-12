package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageSync，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_message_sync")
public class OdmMessageSync extends BaseEntity {
    /** syncId。 */
    @TableId("sync_id")
    private Long syncId;
    /** accountId。 */
    private Long accountId;
    /** startedAt。 */
    private LocalDateTime startedAt;
    /** finishedAt。 */
    private LocalDateTime finishedAt;
    /** syncStatus。 */
    private String syncStatus;
    /** receivedCount。 */
    private Integer receivedCount;
    /** duplicateCount。 */
    private Integer duplicateCount;
    /** failedCount。 */
    private Integer failedCount;
    /** cursorBefore。 */
    private String cursorBefore;
    /** cursorAfter。 */
    private String cursorAfter;
    /** errorCode。 */
    private String errorCode;
}
