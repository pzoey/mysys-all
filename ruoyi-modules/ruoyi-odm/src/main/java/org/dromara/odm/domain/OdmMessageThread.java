package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageThread，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_message_thread")
public class OdmMessageThread extends BaseEntity {
    /** threadId。 */
    @TableId("thread_id")
    private Long threadId;
    /** accountId。 */
    private Long accountId;
    /** threadKey。 */
    private String threadKey;
    /** subject。 */
    private String subject;
}
