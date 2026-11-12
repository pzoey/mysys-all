package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmCustomerCommunication;
/** D19 CustomerCommunication展示数据。 */
@Data @AutoMapper(target = OdmCustomerCommunication.class)
public class OdmCustomerCommunicationVo implements Serializable {
    private Long communicationId;
    private String communicationCode;
    private String requestKey;
    private String requestHash;
    private Long customerId;
    private Long contactId;
    private String communicationType;
    private String direction;
    private LocalDateTime occurredAt;
    private String subject;
    private String content;
    private String participantUserIds;
    private String nextPlan;
    private LocalDateTime nextAt;
    private Long nextOwnerId;
    private String approvalId;
    private String approvalSource; 
    private String customerName;
    private String contactName;
    private String nextOwnerName;
    private LocalDateTime createTime;
}
