package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 CustomerMessage，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_customer_message")
public class OdmCustomerMessage extends BaseEntity {
    /** messageId。 */
    @TableId("message_id")
    private Long messageId;
    /** accountId。 */
    private Long accountId;
    /** threadId。 */
    private Long threadId;
    /** externalId。 */
    private String externalId;
    /** rfcMessageId。 */
    private String rfcMessageId;
    /** inReplyTo。 */
    private String inReplyTo;
    /** referencesText。 */
    private String referencesText;
    /** channel。 */
    private String channel;
    /** sender。 */
    private String sender;
    /** subject。 */
    private String subject;
    /** bodyText。 */
    private String bodyText;
    /** bodyHtml。 */
    private String bodyHtml;
    /** rawOssId。 */
    private Long rawOssId;
    /** receivedAt。 */
    private LocalDateTime receivedAt;
    /** status。 */
    private String status;
    /** customerId。 */
    private Long customerId;
    /** assigneeId。 */
    private Long assigneeId;
    /** rawContent。 */
    private String rawContent;
    /** contentHash。 */
    private String contentHash;
    /** originTaskId。 */
    private Long originTaskId;
}
