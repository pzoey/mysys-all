package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmCustomerMessage;
/** D19 CustomerMessage展示数据。 */
@Data @AutoMapper(target = OdmCustomerMessage.class)
public class OdmCustomerMessageVo implements Serializable {
    private Long messageId;
    private Long accountId;
    private Long threadId;
    private String externalId;
    private String rfcMessageId;
    private String inReplyTo;
    private String referencesText;
    private String channel;
    private String sender;
    private String subject;
    private String bodyText;
    private String bodyHtml;
    private Long rawOssId;
    private LocalDateTime receivedAt;
    private String status;
    private Long customerId;
    private Long assigneeId;
    private String rawContent;
    private String contentHash;
    private Long originTaskId; 
    private String customerName;
    private String assigneeName;
    private String projectNames;
    private String leadTaskNames;
    private LocalDateTime createTime;
}
