package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageAttachment，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_message_attachment")
public class OdmMessageAttachment extends BaseEntity {
    /** attachmentId。 */
    @TableId("attachment_id")
    private Long attachmentId;
    /** messageId。 */
    private Long messageId;
    /** ossId。 */
    private Long ossId;
    /** contentType。 */
    private String contentType;
    /** fileSize。 */
    private Long fileSize;
    /** contentId。 */
    private String contentId;
}
