package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageParticipant，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_message_participant")
public class OdmMessageParticipant extends BaseEntity {
    /** participantId。 */
    @TableId("participant_id")
    private Long participantId;
    /** messageId。 */
    private Long messageId;
    /** participantRole。 */
    private String participantRole;
    /** address。 */
    private String address;
    /** displayName。 */
    private String displayName;
}
