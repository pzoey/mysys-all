package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 CustomerCommunication，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_customer_communication")
public class OdmCustomerCommunication extends BaseEntity {
    /** communicationId。 */
    @TableId("communication_id")
    private Long communicationId;
    /** communicationCode。 */
    private String communicationCode;
    /** requestKey。 */
    private String requestKey;
    /** requestHash。 */
    private String requestHash;
    /** customerId。 */
    private Long customerId;
    /** contactId。 */
    private Long contactId;
    /** communicationType。 */
    private String communicationType;
    /** direction。 */
    private String direction;
    /** occurredAt。 */
    private LocalDateTime occurredAt;
    /** subject。 */
    private String subject;
    /** content。 */
    private String content;
    /** participantUserIds。 */
    private String participantUserIds;
    /** nextPlan。 */
    private String nextPlan;
    /** nextAt。 */
    private LocalDateTime nextAt;
    /** nextOwnerId。 */
    private Long nextOwnerId;
    /** approvalId。 */
    private String approvalId;
    /** approvalSource。 */
    private String approvalSource;
}
