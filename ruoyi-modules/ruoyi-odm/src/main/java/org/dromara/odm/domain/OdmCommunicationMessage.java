package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 CommunicationMessage，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_communication_message")
public class OdmCommunicationMessage extends BaseEntity {
    /** id。 */
    @TableId("id")
    private Long id;
    /** communicationId。 */
    private Long communicationId;
    /** messageId。 */
    private Long messageId;
}
